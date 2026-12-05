public record Consultation(String consultationID, Appointment appointment, ClinicalRecord record,
                           String observations, String diagnoses, String treatmentRecommendation,
                           String followUpRequirements, String additionalInformation) {
    public Consultation {
        Checks.required(appointment, "Appointment");
        Checks.required(record, "Clinical record");
        observations = Checks.text(observations, "Observations");
        diagnoses = diagnoses == null ? "" : diagnoses.strip();
        treatmentRecommendation = treatmentRecommendation == null ? "" : treatmentRecommendation.strip();
        followUpRequirements = followUpRequirements == null ? "" : followUpRequirements.strip();
        additionalInformation = additionalInformation == null ? "" : additionalInformation.strip();
        if (!appointment.getPatient().equals(record.patient()))
            throw new IllegalArgumentException("Clinical record must belong to the appointment's patient.");
    }

    @Override public String toString() {
        return appointment + " | Observations: " + observations + " | Diagnoses: " + diagnoses
                + " | Treatment: " + treatmentRecommendation + " | Follow-up: " + followUpRequirements
                + " | Notes: " + additionalInformation;
    }
}
