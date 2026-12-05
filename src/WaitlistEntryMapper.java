
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Persists waitlist entries and identifies eligible patients for appointment availability. */
public final class WaitlistEntryMapper extends AbstractMapper<WaitlistEntry> {
    WaitlistEntryMapper(MapperContext context) { super(context); }

    /**
     * Creates a waitlist entry without an associated administrative staff member.
     * @param patient patient joining the waitlist
     * @param professional requested professional, if applicable
     * @param speciality requested speciality, if applicable
     * @param from requested start date, if applicable
     * @param to requested end date, if applicable
     * @param priority waitlist priority from 1 to 3
     * @return newly created waitlist entry
     * @throws IllegalArgumentException if the entry is invalid or duplicated
     */
    public WaitlistEntry join(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                             LocalDate from, LocalDate to, int priority) {
        return join(patient, professional, speciality, from, to, priority, null);
    }

    /**
     * Creates a waitlist entry with optional administrative staff information.
     * @param patient patient joining the waitlist
     * @param professional requested professional, if applicable
     * @param speciality requested speciality, if applicable
     * @param from requested start date, if applicable
     * @param to requested end date, if applicable
     * @param priority waitlist priority from 1 to 3
     * @param staff associated administrative staff member, or null
     * @return newly created waitlist entry
     * @throws IllegalArgumentException if the entry is invalid or duplicated
     */
    public WaitlistEntry join(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                             LocalDate from, LocalDate to, int priority, AdministrativeStaff staff) {
        if (professional != null && speciality != null) throw new IllegalArgumentException("Choose one waitlist target.");
        WaitlistEntry entry = create(id("W"), patient, professional, speciality, from, to, priority, "waiting", staff);

        // Prevent duplicate active entries for the same patient and search criteria.
        boolean duplicate = findWaiting().stream().anyMatch(e -> e.getPatient().equals(patient)
                && java.util.Objects.equals(e.getProfessional(), professional) && java.util.Objects.equals(e.getSpeciality(), speciality)
                && java.util.Objects.equals(e.getDateFrom(), from) && java.util.Objects.equals(e.getDateTo(), to));
        if (duplicate) throw new IllegalArgumentException("Patient is already on this waitlist.");
        execute("INSERT INTO WaitlistEntry(entryID, patientID, professionalID, specialityID, entryType, priority, status, dateFrom, dateTo, staffID) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", entry.getEntryID(), patient.getPatientID(),
                professional == null ? null : professional.getProfessionalID(), speciality == null ? null : speciality.getSpecialtyID(),
                professional != null ? "professional" : speciality != null ? "speciality" : "date", priority, "waiting", from == null ? null : from.toString(), to == null ? null : to.toString(), staff == null ? null : staff.staffID());
        return entry;
    }

    /**
     * Searches for available appointments matching the patient's waitlist criteria.
     * @param patient patient requesting availability
     * @param professional requested professional, if applicable
     * @param speciality requested speciality, if applicable
     * @param from requested start date, if applicable
     * @param to requested end date, if applicable
     * @return matching availability without patient scheduling conflicts
     * @throws IllegalArgumentException if the search criteria are invalid
     */
    public List<Availability> availableFor(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                                           LocalDate from, LocalDate to) {
        if (professional != null && speciality != null) throw new IllegalArgumentException("Choose one waitlist target.");

        // Reuse domain matching rules without persisting a temporary waitlist entry.
        WaitlistEntry criteria = create("search", patient, professional, speciality, from, to, 3, "waiting", null);
        return context.availabilityMapper.findAvailable(null, null, java.time.LocalDateTime.MIN, java.time.LocalDateTime.MAX)
                .stream().filter(criteria::matches).filter(s -> !context.appointmentMapper.patientHasConflict(patient, s, null)).toList();
    }

    /**
     * Retrieves active waitlist entries ordered by priority and database insertion order.
     * @return ordered waiting entries
     */
    public List<WaitlistEntry> findWaiting() {
        return loadMany("SELECT * FROM WaitlistEntry WHERE status='waiting' ORDER BY priority, rowid");
    }

    /**
     * Identifies eligible waitlisted patients for a cancelled appointment.
     * Checks matching criteria, scheduling conflicts and referral requirements.
     * @param cancelled cancelled appointment
     * @return eligible entries with at most one entry per patient
     */
    public List<WaitlistEntry> eligible(Appointment cancelled) {
        // Avoid listing the same patient multiple times when several entries match.
        Set<String> patients = new HashSet<>();
        return findWaiting().stream().filter(e -> e.matches(cancelled.getSlot()))
                .filter(e -> !e.getPatient().equals(cancelled.getPatient()))
                .filter(e -> !context.appointmentMapper.patientHasConflict(e.getPatient(), cancelled.getSlot(), null))
                .filter(e -> !cancelled.getService().isReferralRequired() || context.referralMapper.findAll().stream()
                        .anyMatch(r -> "approved".equals(r.getStatus()) && r.isValidFor(e.getPatient(), cancelled.getProfessional(), cancelled.getService())))
                .filter(e -> patients.add(e.getPatient().getPatientID()))
                .toList();
    }

    /**
     * Marks a waiting entry as removed.
     * @param id waitlist entry identifier
     * @throws IllegalArgumentException if the waiting entry does not exist
     */
    public void remove(String id) { remove(id, null); }

    /**
     * Marks a waiting entry as removed and optionally records the responsible staff member.
     * @param id waitlist entry identifier
     * @param staff responsible staff member, or null
     * @throws IllegalArgumentException if the waiting entry does not exist
     */
    public void remove(String id, AdministrativeStaff staff) {
        context.transaction(() -> { update(id, "status", "removed"); assignStaff(id, staff); return null; });
    }

    /**
     * Changes the priority of an active waitlist entry.
     * @param id waitlist entry identifier
     * @param priority new priority from 1 to 3
     * @throws IllegalArgumentException if the priority or entry is invalid
     */
    public void changePriority(String id, int priority) { changePriority(id, priority, null); }

    /**
     * Changes waitlist priority and optionally records the responsible staff member.
     * @param id waitlist entry identifier
     * @param priority new priority from 1 to 3
     * @param staff responsible staff member, or null
     * @throws IllegalArgumentException if the priority or entry is invalid
     */
    public void changePriority(String id, int priority, AdministrativeStaff staff) {
        if (priority < 1 || priority > 3) throw new IllegalArgumentException("Priority must be 1, 2 or 3.");
        context.transaction(() -> { update(id, "priority", priority); assignStaff(id, staff); return null; });
    }

    private void assignStaff(String id, AdministrativeStaff staff) {
        if (staff != null) execute("UPDATE WaitlistEntry SET staffID=? WHERE entryID=?", staff.staffID(), id);
    }

    private void update(String id, String field, Object value) {
        // Only active waiting entries can be modified through this operation.
        if (execute("UPDATE WaitlistEntry SET " + field + "=? WHERE entryID=? AND status='waiting'", value, id) != 1)
            throw new IllegalArgumentException("Waiting entry was not found.");
    }

    // Close matching waitlist entries when the patient successfully books an appointment.
    void booked(Appointment appointment) {
        for (WaitlistEntry entry : findWaiting()) {
            if (entry.getPatient().equals(appointment.getPatient()) && entry.matches(appointment.getSlot()))
                update(entry.getEntryID(), "status", "booked");
        }
    }

    // Centralize construction of the three supported waitlist entry subtypes.
    private WaitlistEntry create(String id, Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                                LocalDate from, LocalDate to, int priority, String status, AdministrativeStaff staff) {
        if (professional != null) return new ProfessionalWaitlistEntry(id, patient, priority, status, from, to, professional, staff);
        if (speciality != null) return new SpecialityWaitlistEntry(id, patient, priority, status, from, to, speciality, staff);
        return new DateRangeWaitlistEntry(id, patient, priority, status, from, to, staff);
    }


    @Override protected WaitlistEntry doLoad(ResultSet r) throws SQLException {
        return create(r.getString("entryID"), context.patientMapper.find(r.getString("patientID")),
                context.healthcareProfessionalMapper.find(r.getString("professionalID")),
                context.medicalSpecialityMapper.find(r.getString("specialityID")), r.getString("dateFrom") == null ? null : LocalDate.parse(r.getString("dateFrom")),
                r.getString("dateTo") == null ? null : LocalDate.parse(r.getString("dateTo")), r.getInt("priority"), r.getString("status"),
                context.administrativeStaffMapper.find(r.getString("staffID")));
    }
}
