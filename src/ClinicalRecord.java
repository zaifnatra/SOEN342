public record ClinicalRecord(String recordID, Patient patient) {
    public ClinicalRecord {
        Checks.text(recordID, "Clinical record ID");
        Checks.required(patient, "Patient");
    }
}
