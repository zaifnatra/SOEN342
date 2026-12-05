
/**
 * Represents the clinical information recorded during an appointment.
 *
 * @param consultationID consultation identifier
 * @param appointment associated appointment
 * @param record patient's clinical record
 * @param observations required clinical observations
 * @param diagnoses recorded diagnoses
 * @param treatmentRecommendation recommended treatment
 * @param followUpRequirements follow-up requirements
 * @param additionalInformation additional clinical notes
 */
public record Consultation(String consultationID, Appointment appointment, ClinicalRecord record,
                           String observations, String diagnoses, String treatmentRecommendation,
                           String followUpRequirements, String additionalInformation) {
    /**
     * Creates a consultation and validates its required information
     * and relationship with the patient's clinical record.
     * @throws IllegalArgumentException if required information is invalid
     *         or the clinical record belongs to another patient
     */
    public Consultation {
        Checks.required(appointment, "Appointment");
        Checks.required(record, "Clinical record");
        observations = Checks.text(observations, "Observations");

        // Normalize optional clinical information to empty strings.
        diagnoses = diagnoses == null ? "" : diagnoses.strip();
        treatmentRecommendation = treatmentRecommendation == null ? "" : treatmentRecommendation.strip();
        followUpRequirements = followUpRequirements == null ? "" : followUpRequirements.strip();
        additionalInformation = additionalInformation == null ? "" : additionalInformation.strip();

        // Ensure the consultation is recorded in the correct patient's record.
        if (!appointment.getPatient().equals(record.patient()))
            throw new IllegalArgumentException("Clinical record must belong to the appointment's patient.");
    }

    /**
     * Returns a readable summary of the consultation.
     * @return appointment and recorded clinical information
     */
    @Override public String toString() {
        return appointment + " | Observations: " + observations + " | Diagnoses: " + diagnoses
                + " | Treatment: " + treatmentRecommendation + " | Follow-up: " + followUpRequirements
                + " | Notes: " + additionalInformation;
    }
}
