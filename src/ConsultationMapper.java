
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists consultations, controls clinical record access and manages follow-up requirements. */
public final class ConsultationMapper extends AbstractMapper<Consultation> {
    ConsultationMapper(MapperContext context) { super(context); }

    /**
     * Finds a consultation by its identifier.
     * @param id consultation identifier
     * @return matching consultation, or null if not found
     */
    public Consultation find(String id) {
        return loadOne("SELECT * FROM Consultation WHERE consultationID=?", id);
    }

    /**
     * Retrieves the consultation associated with an appointment.
     * @param appointmentID appointment identifier
     * @return associated consultation, or null if not found
     */
    public Consultation forAppointment(String appointmentID) {
        return loadOne("SELECT * FROM Consultation WHERE appointmentID=?", appointmentID);
    }

    /**
     * Retrieves consultations associated with a healthcare professional.
     * @param professionalID professional identifier
     * @return matching consultations
     */
    public List<Consultation> findByProfessional(String professionalID) {
        return loadMany("SELECT c.* FROM Consultation c JOIN Appointment a ON a.appointmentID=c.appointmentID WHERE a.professionalID=? ORDER BY c.rowid", professionalID);
    }

    /**
     * Retrieves a patient's consultations for an authorized treating professional.
     * @param patientID patient identifier
     * @param professionalID requesting professional identifier
     * @return consultations belonging to the patient's clinical record
     * @throws IllegalArgumentException if no confirmed treating relationship exists
     */
    public List<Consultation> clinicalRecord(String patientID, String professionalID) {
        // Restrict clinical record access to professionals with a confirmed appointment for the patient.
        boolean treating = context.appointmentMapper.findAll().stream().anyMatch(a -> a.isConfirmed()
                && a.getPatient().getPatientID().equals(patientID)
                && a.getProfessional().getProfessionalID().equals(professionalID));
        if (!treating) throw new IllegalArgumentException("Access denied: no treating relationship with this patient.");
        context.log(professionalID, "view clinical record", patientID);
        return loadMany("SELECT c.* FROM Consultation c JOIN ClinicalRecord r ON r.recordID=c.recordID WHERE r.patientID=? ORDER BY c.rowid", patientID);
    }

    /**
     * Records a consultation using an appointment and its patient's clinical record.
     * @param appointment associated appointment
     * @param record patient's clinical record
     * @param observations clinical observations
     * @param diagnoses recorded diagnoses
     * @param treatment treatment recommendations
     * @param followUp follow-up requirements
     * @param notes additional information
     * @return newly recorded consultation
     * @throws IllegalArgumentException if the supplied information is invalid
     */
    public Consultation newConsultation(Appointment appointment, ClinicalRecord record, String observations,
                                        String diagnoses, String treatment, String followUp, String notes) {
        Checks.required(appointment, "Appointment");
        Checks.required(record, "Clinical record");
        ClinicalRecord saved = Checks.required(context.clinicalRecordMapper.findForPatient(appointment.getPatient().getPatientID()), "Clinical record");
        if (!saved.recordID().equals(record.recordID())) throw new IllegalArgumentException("Clinical record belongs to another patient.");
        return newConsultation(appointment.getAppointmentID(), appointment.getProfessional().getProfessionalID(), observations, diagnoses, treatment, followUp, notes);
    }

    /**
     * Records a consultation and its activity log within a transaction.
     * @param appointmentID associated appointment identifier
     * @param professionalID treating professional identifier
     * @param observations required clinical observations
     * @param diagnoses recorded diagnoses
     * @param treatment treatment recommendations
     * @param followUp follow-up requirements
     * @param notes additional information
     * @return newly recorded consultation
     * @throws IllegalArgumentException if authorization or consultation validation fails
     */
    public Consultation newConsultation(String appointmentID, String professionalID, String observations,
            String diagnoses, String treatment, String followUp, String notes) {
        Checks.text(observations, "Observations");
        return context.transaction(() -> {
            Appointment appointment = authorizedAppointment(appointmentID, professionalID);

            // Prevent consultations from being recorded before the scheduled appointment starts.
            if (appointment.getSlot().getStart().isAfter(java.time.LocalDateTime.now(java.time.ZoneId.of("America/Montreal"))))
                throw new IllegalArgumentException("A consultation cannot be recorded before the appointment starts.");

            // Each appointment can have at most one consultation.
            if (forAppointment(appointmentID) != null)
                throw new IllegalArgumentException("This appointment already has a consultation.");
            ClinicalRecord record = context.clinicalRecordMapper.findOrCreate(appointment.getPatient());
            Consultation c = new Consultation(id("CO"), appointment, record, observations, diagnoses, treatment, followUp, notes);
            execute("INSERT INTO Consultation VALUES (?, ?, ?, ?, ?, ?, ?, ?)", c.consultationID(), appointmentID,
                    record.recordID(), c.observations(), c.diagnoses(), c.treatmentRecommendation(), c.followUpRequirements(), c.additionalInformation());
            context.log(professionalID, "record consultation", c.consultationID());
            return c;
        });
    }

    /**
     * Updates follow-up requirements for an existing consultation.
     * This operation records the requirements but does not book an appointment.
     * @param consultationID consultation identifier
     * @param professionalID requesting professional identifier
     * @param requirements nonblank follow-up requirements
     * @throws IllegalArgumentException if authorization or validation fails
     */
    public void requestFollowUp(String consultationID, String professionalID, String requirements) {
        String valid = Checks.text(requirements, "Follow-up requirements");
        context.transaction(() -> {
            Consultation c = Checks.required(find(consultationID), "Consultation");
            authorizedAppointment(c.appointment().getAppointmentID(), professionalID);
            execute("UPDATE Consultation SET followUpRequirements=? WHERE consultationID=?", valid, consultationID);
            context.log(professionalID, "request follow-up", consultationID);
            return null;
        });
    }

    // Centralize authorization rules for consultation and follow-up operations.
    private Appointment authorizedAppointment(String id, String professionalID) {
        Appointment a = Checks.required(context.appointmentMapper.find(id), "Appointment");
        if (!a.isConfirmed() || !a.getProfessional().getProfessionalID().equals(professionalID))
            throw new IllegalArgumentException("Access denied: select a confirmed appointment assigned to this professional.");
        return a;
    }

    /** {@inheritDoc} */
    @Override protected Consultation doLoad(ResultSet r) throws SQLException {
        return new Consultation(r.getString("consultationID"), context.appointmentMapper.find(r.getString("appointmentID")),
                context.clinicalRecordMapper.find(r.getString("recordID")), r.getString("observations"), r.getString("diagnoses"),
                r.getString("treatmentRecommendation"), r.getString("followUpRequirements"), r.getString("additionalInformation"));
    }
}

