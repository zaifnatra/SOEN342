import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Persists appointments and coordinates booking, cancellation, rescheduling and arrival rules. */
public class AppointmentMapper extends AbstractMapper<Appointment> {
    AppointmentMapper() { super(null); }
    AppointmentMapper(MapperContext context) { super(context); }

    /**
     * Finds a stored record by its persistent identifier.
     * @param id persistent identifier
     * @return matching object, or null if not found
     */
    public Appointment find(String id) { return loadOne("SELECT * FROM Appointment WHERE appointmentID=?", id); }

    /**
     * Retrieves all stored records.
     * @return list of stored objects
     */
    public List<Appointment> findAll() { return loadMany("SELECT * FROM Appointment ORDER BY rowid"); }

    /**
     * Checks for overlapping confirmed appointments for a professional.
     * @param professionalID professional identifier
     * @param date appointment date
     * @param start interval start
     * @param end interval end
     * @return whether a confirmed appointment overlaps
     */
    public boolean hasConflict(String professionalID, LocalDate date, LocalTime start, LocalTime end) {
        return findAll().stream().anyMatch(a -> a.isConfirmed()
                && a.getProfessional().getProfessionalID().equals(professionalID) && a.overlaps(date, start, end));
    }

    /**
     * Checks for overlapping confirmed appointments for a patient.
     * @param patient patient to check
     * @param slot availability slot to check
     * @param exceptID appointment identifier to exclude from the check
     * @return whether a confirmed appointment overlaps
     */
    boolean patientHasConflict(Patient patient, Availability slot, String exceptID) {
        return findAll().stream().anyMatch(a -> !a.getAppointmentID().equals(exceptID) && a.isConfirmed()
                && a.getPatient().equals(patient) && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()));
    }

    private void validate(Patient patient, HealthcareProfessional professional, ClinicLocation clinic,
                          MedicalService service, Availability slot, Referral referral, String exceptID) {
        // Apply domain constructor rules before checking persistent scheduling conflicts.
        new Appointment("validation", patient, professional, clinic, service, slot, referral);
        if (referral != null && !"approved".equals(referral.getStatus()))
            throw new IllegalArgumentException("Referral must be approved.");
        if (context.availabilityMapper.find(slot.getAvailabilityID()) == null)
            throw new IllegalArgumentException("Availability was not found.");
        if (findAll().stream().anyMatch(a -> !a.getAppointmentID().equals(exceptID) && a.isConfirmed()
                && a.getProfessional().equals(professional) && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime())))
            throw new IllegalArgumentException("The professional already has an appointment during this time.");
        context.resourceMapper.validate(service, slot, exceptID);
        if (patientHasConflict(patient, slot, exceptID))
            throw new IllegalArgumentException("The patient already has an appointment during this time.");
    }
 /**
     * Creates a confirmed appointment and updates resource reservations and waitlist state in one transaction.
     * @param patient patient receiving care
     * @param professional treating professional
     * @param clinic clinic location
     * @param service requested service
     * @param slot selected availability slot
     * @param referral optional referral
     * @return confirmed appointment
     * @throws IllegalArgumentException if booking validation fails
     */
    public Appointment newAppointment(Patient patient, HealthcareProfessional professional, ClinicLocation clinic,
                                      MedicalService service, Availability slot, Referral referral) {
        return context.transaction(() -> {
            validate(patient, professional, clinic, service, slot, referral, null);
            String id = id("AP");
            execute("INSERT INTO Appointment(appointmentID, patientID, professionalID, locationID, serviceID, availabilityID, referralID, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", id, patient.getPatientID(),
                    professional.getProfessionalID(), clinic.getLocationID(), service.getServiceID(), slot.getAvailabilityID(),
                    referral == null ? null : referral.getReferralID(), "confirmed");
            Appointment appointment = find(id);
            context.resourceMapper.reserve(appointment);
            context.waitlistEntryMapper.booked(appointment);
            return appointment;
        });
    }
   /**
     * Cancels an editable appointment and identifies eligible waitlisted patients.
     * @param id appointment identifier
     * @return eligible waitlist entries
     * @throws IllegalArgumentException if the appointment cannot be changed
     */
    public List<WaitlistEntry> cancelAppointment(String id) {
        return context.transaction(() -> {
            Appointment a = editable(id);
            execute("UPDATE Appointment SET status='cancelled' WHERE appointmentID=?", id);
            loadedObjects.remove(id);
            return context.waitlistEntryMapper.eligible(a);
        });
    }

    /**
     * Moves an editable appointment to a validated slot.
     * @param id appointment identifier
     * @param slot replacement availability slot
     * @return rescheduled appointment
     * @throws IllegalArgumentException if the appointment or replacement slot is invalid
     */

    public Appointment reschedule(String id, Availability slot) {
        return context.transaction(() -> {
            Appointment a = editable(id);
            // Exclude the appointment being moved from its own conflict checks.
            validate(a.getPatient(), a.getProfessional(), a.getClinic(), a.getService(), slot, a.getReferral(), id);
            execute("UPDATE Appointment SET availabilityID=? WHERE appointmentID=?", slot.getAvailabilityID(), id);
            loadedObjects.remove(id);
            Appointment moved = find(id);
            context.waitlistEntryMapper.booked(moved);
            return moved;
        });
    }

    private Appointment editable(String id) {
        Appointment a = Checks.required(find(id), "Appointment");
        if (!a.isConfirmed()) throw new IllegalArgumentException("Appointment is already cancelled.");
        // Protect appointments that already have arrival or consultation history
        if (context.consultationMapper.forAppointment(id) != null || hasArrived(id))
            throw new IllegalArgumentException("An appointment with an arrival or consultation cannot be changed.");
        return a;
    }
 /**
     * Records arrival for a confirmed appointment on its scheduled date in Montreal time.
     * @param id appointment identifier
     * @throws IllegalArgumentException if the appointment is missing, cancelled or scheduled for another date
     */
    public void registerArrival(String id) {
        Appointment a = Checks.required(find(id), "Appointment");
        if (!a.isConfirmed()) throw new IllegalArgumentException("A cancelled appointment cannot arrive.");
        var now = java.time.LocalDateTime.now(java.time.ZoneId.of("America/Montreal"));
        if (!a.getSlot().getDate().equals(now.toLocalDate()))
            throw new IllegalArgumentException("Arrival can only be registered on the appointment date.");
        execute("INSERT OR IGNORE INTO PatientArrival VALUES (?, ?)", id, now.toString());
    }
  /**
     * Checks whether an arrival record exists.
     * @param id appointment identifier
     * @return whether arrival has been recorded
     */
    public boolean hasArrived(String id) {
        return sql(db -> {
            try (ResultSet r = findRow(db, "SELECT 1 FROM PatientArrival WHERE appointmentID=?", id)) { return r.next(); }
        });
    }
    /**
     * Changes appointment status through the cancellation workflow.
     * @param id appointment identifier
     * @param status requested status; only cancelled is supported
     * @throws IllegalArgumentException if the status is unsupported or cancellation is invalid
     */
    public void updateStatus(String id, String status) {
        if (!"cancelled".equals(status)) throw new IllegalArgumentException("Only cancellation is supported.");
        cancelAppointment(id);
    }

    @Override protected Appointment doLoad(ResultSet r) throws SQLException {
        String id = r.getString("appointmentID");
        Appointment a = new Appointment(id, context.patientMapper.find(r.getString("patientID")),
                context.healthcareProfessionalMapper.find(r.getString("professionalID")),
                context.clinicLocationMapper.find(r.getString("locationID")), context.medicalServiceMapper.find(r.getString("serviceID")),
                context.availabilityMapper.find(r.getString("availabilityID")),
                r.getString("referralID") == null ? null : context.referralMapper.find(r.getString("referralID")));
        if ("cancelled".equals(r.getString("status"))) a.cancel();
        return a;
    }
}
