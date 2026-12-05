
/**
 * Represents a clinical record associated with a patient.
 *
 * @param recordID unique clinical record identifier
 * @param patient patient associated with the record
 */
public record ClinicalRecord(String recordID, Patient patient) {
    /**
     * Creates a clinical record and validates its required information.
     * @throws IllegalArgumentException if the identifier or patient is invalid
     */
    public ClinicalRecord {
        Checks.text(recordID, "Clinical record ID");
        Checks.required(patient, "Patient");
    }
}
