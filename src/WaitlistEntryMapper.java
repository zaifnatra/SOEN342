import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class WaitlistEntryMapper extends AbstractMapper<WaitlistEntry> {
    WaitlistEntryMapper(MapperContext context) { super(context); }

    public WaitlistEntry join(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                             LocalDate from, LocalDate to, int priority) {
        return join(patient, professional, speciality, from, to, priority, null);
    }

    public WaitlistEntry join(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                             LocalDate from, LocalDate to, int priority, AdministrativeStaff staff) {
        if (professional != null && speciality != null) throw new IllegalArgumentException("Choose one waitlist target.");
        WaitlistEntry entry = create(id("W"), patient, professional, speciality, from, to, priority, "waiting", staff);
        boolean duplicate = findWaiting().stream().anyMatch(e -> e.getPatient().equals(patient)
                && java.util.Objects.equals(e.getProfessional(), professional) && java.util.Objects.equals(e.getSpeciality(), speciality)
                && java.util.Objects.equals(e.getDateFrom(), from) && java.util.Objects.equals(e.getDateTo(), to));
        if (duplicate) throw new IllegalArgumentException("Patient is already on this waitlist.");
        execute("INSERT INTO WaitlistEntry(entryID, patientID, professionalID, specialityID, entryType, priority, status, dateFrom, dateTo, staffID) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", entry.getEntryID(), patient.getPatientID(),
                professional == null ? null : professional.getProfessionalID(), speciality == null ? null : speciality.getSpecialtyID(),
                professional != null ? "professional" : speciality != null ? "speciality" : "date", priority, "waiting", from == null ? null : from.toString(), to == null ? null : to.toString(), staff == null ? null : staff.staffID());
        return entry;
    }

    public List<Availability> availableFor(Patient patient, HealthcareProfessional professional, MedicalSpeciality speciality,
                                           LocalDate from, LocalDate to) {
        if (professional != null && speciality != null) throw new IllegalArgumentException("Choose one waitlist target.");
        WaitlistEntry criteria = create("search", patient, professional, speciality, from, to, 3, "waiting", null);
        return context.availabilityMapper.findAvailable(null, null, java.time.LocalDateTime.MIN, java.time.LocalDateTime.MAX)
                .stream().filter(criteria::matches).filter(s -> !context.appointmentMapper.patientHasConflict(patient, s, null)).toList();
    }

    public List<WaitlistEntry> findWaiting() {
        return loadMany("SELECT * FROM WaitlistEntry WHERE status='waiting' ORDER BY priority, rowid");
    }

    public List<WaitlistEntry> eligible(Appointment cancelled) {
        Set<String> patients = new HashSet<>();
        return findWaiting().stream().filter(e -> e.matches(cancelled.getSlot()))
                .filter(e -> !e.getPatient().equals(cancelled.getPatient()))
                .filter(e -> !context.appointmentMapper.patientHasConflict(e.getPatient(), cancelled.getSlot(), null))
                .filter(e -> !cancelled.getService().isReferralRequired() || context.referralMapper.findAll().stream()
                        .anyMatch(r -> "approved".equals(r.getStatus()) && r.isValidFor(e.getPatient(), cancelled.getProfessional(), cancelled.getService())))
                .filter(e -> patients.add(e.getPatient().getPatientID()))
                .toList();
    }

    public void remove(String id) { remove(id, null); }
    public void remove(String id, AdministrativeStaff staff) {
        context.transaction(() -> { update(id, "status", "removed"); assignStaff(id, staff); return null; });
    }
    public void changePriority(String id, int priority) { changePriority(id, priority, null); }
    public void changePriority(String id, int priority, AdministrativeStaff staff) {
        if (priority < 1 || priority > 3) throw new IllegalArgumentException("Priority must be 1, 2 or 3.");
        context.transaction(() -> { update(id, "priority", priority); assignStaff(id, staff); return null; });
    }
    private void assignStaff(String id, AdministrativeStaff staff) {
        if (staff != null) execute("UPDATE WaitlistEntry SET staffID=? WHERE entryID=?", staff.staffID(), id);
    }
    private void update(String id, String field, Object value) {
        if (execute("UPDATE WaitlistEntry SET " + field + "=? WHERE entryID=? AND status='waiting'", value, id) != 1)
            throw new IllegalArgumentException("Waiting entry was not found.");
    }

    void booked(Appointment appointment) {
        for (WaitlistEntry entry : findWaiting()) {
            if (entry.getPatient().equals(appointment.getPatient()) && entry.matches(appointment.getSlot()))
                update(entry.getEntryID(), "status", "booked");
        }
    }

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
