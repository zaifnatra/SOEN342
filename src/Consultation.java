/** Represents the clinical information recorded during an appointment. */
public final class Consultation {
    private final String consultationID;
    private final Appointment appointment;
    private final ClinicalRecord record;
    private final String observations;
    private final String diagnoses;
    private final String treatmentRecommendation;
    private final String followUpRequirements;
    private final String additionalInformation;

    /**
     * Creates a consultation and validates its required information
     * and relationship with the patient's clinical record.
     * @param consultationID consultation identifier
     * @param appointment associated appointment
     * @param record patient's clinical record
     * @param observations required clinical observations
     * @param diagnoses recorded diagnoses
     * @param treatmentRecommendation recommended treatment
     * @param followUpRequirements follow-up requirements
     * @param additionalInformation additional clinical notes
     * @throws IllegalArgumentException if required information is invalid
     *         or the clinical record belongs to another patient
     */
    public Consultation(String consultationID, Appointment appointment, ClinicalRecord record,
                        String observations, String diagnoses, String treatmentRecommendation,
                        String followUpRequirements, String additionalInformation) {
        this.consultationID = consultationID;
        this.appointment = Checks.required(appointment, "Appointment");
        this.record = Checks.required(record, "Clinical record");
        this.observations = Checks.text(observations, "Observations");
        this.diagnoses = diagnoses == null ? "" : diagnoses.strip();
        this.treatmentRecommendation = treatmentRecommendation == null ? "" : treatmentRecommendation.strip();
        this.followUpRequirements = followUpRequirements == null ? "" : followUpRequirements.strip();
        this.additionalInformation = additionalInformation == null ? "" : additionalInformation.strip();

        if (!appointment.getPatient().equals(record.patient()))
            throw new IllegalArgumentException("Clinical record must belong to the appointment's patient.");
    }

    /** @return consultation identifier */
    public String consultationID() { return consultationID; }
    /** @return associated appointment */
    public Appointment appointment() { return appointment; }
    /** @return patient's clinical record */
    public ClinicalRecord record() { return record; }
    /** @return clinical observations */
    public String observations() { return observations; }
    /** @return recorded diagnoses */
    public String diagnoses() { return diagnoses; }
    /** @return recommended treatment */
    public String treatmentRecommendation() { return treatmentRecommendation; }
    /** @return follow-up requirements */
    public String followUpRequirements() { return followUpRequirements; }
    /** @return additional clinical notes */
    public String additionalInformation() { return additionalInformation; }
    
    /** @return appointment and recorded clinical information */
    @Override public String toString() {
        return appointment + " | Observations: " + observations + " | Diagnoses: " + diagnoses
                + " | Treatment: " + treatmentRecommendation + " | Follow-up: " + followUpRequirements
                + " | Notes: " + additionalInformation;
    }
}
