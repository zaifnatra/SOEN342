import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class AppointmentMapper extends AbstractMapper<Appointment> {
    AppointmentMapper() { super(null); }
    AppointmentMapper(MapperContext context) { super(context); }

    public boolean hasConflict(String professionalID, LocalDate date, LocalTime start, LocalTime end) {
        return sql(db -> {
            try (ResultSet row = findRow(db, "SELECT COUNT(*) AS n FROM Appointment a JOIN Availability v ON v.availabilityID=a.availabilityID JOIN Professional_Schedule s ON s.scheduleID=v.scheduleID WHERE a.status <> 'cancelled' AND s.professionalID=? AND v.date=? AND v.startTime<? AND ?<v.endTime", professionalID, date.toString(), end.toString(), start.toString())) {
                row.next(); return row.getLong("n") > 0;
            }
        });
    }

    public Appointment newAppointment(Patient patient, HealthcareProfessional professional, ClinicLocation clinic, MedicalService service, Availability slot, Referral referral) {
        if (!slot.getSchedule().getProfessional().equals(professional) || !slot.getSchedule().getClinic().equals(clinic)) throw new IllegalArgumentException("The slot does not belong to that professional and clinic.");
        if (hasConflict(professional.getProfessionalID(), slot.getDate(), slot.getStartTime(), slot.getEndTime())) throw new IllegalArgumentException("The professional already has an appointment during this time.");
        if (findAll().stream().anyMatch(a -> a.isConfirmed() && a.getPatient().equals(patient) && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()))) throw new IllegalArgumentException("The patient already has an appointment during this time.");
        if ((service.isReferralRequired() && referral == null) || (referral != null && !referral.isValidFor(patient, professional, service))) throw new IllegalArgumentException("A valid referral for this patient and professional/specialty is required.");
        String id = id("AP");
        execute("INSERT INTO Appointment VALUES (?, ?, ?, ?, ?, ?, ?, ?)", id, patient.getPatientID(), professional.getProfessionalID(), clinic.getLocationID(), service.getServiceID(), slot.getAvailabilityID(), referral == null ? null : referral.getReferralID(), "confirmed");
        return loadOne("SELECT * FROM Appointment WHERE appointmentID = ?", id);
    }
    
    public List<Appointment> findAll() { 
        return loadMany("SELECT * FROM Appointment ORDER BY appointmentID"); 
    }
    
    public void updateStatus(String appointmentID, String status) { execute("UPDATE Appointment SET status=? WHERE appointmentID=?", Checks.text(status, "Appointment status"), appointmentID); loadedObjects.remove(appointmentID); }
    @Override protected Appointment doLoad(ResultSet r) throws SQLException {
        String id = r.getString("appointmentID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                Appointment a = new Appointment(id, context.patientMapper.find(r.getString("patientID")), context.healthcareProfessionalMapper.find(r.getString("professionalID")), context.clinicLocationMapper.find(r.getString("locationID")), context.medicalServiceMapper.find(r.getString("serviceID")), context.availabilityMapper.loadOne("SELECT * FROM Availability WHERE availabilityID=?", r.getString("availabilityID")), r.getString("referralID") == null ? null : context.referralMapper.find(r.getString("referralID")));
                if (!"confirmed".equals(r.getString("status"))) a.cancel();
                return a;
            } catch (SQLException e) { throw DatabaseConnection.persistenceError("loading appointment", e); }
        });
    }
}
