import java.util.Objects;

/** Represents a clinical record associated with a patient. */
public final class ClinicalRecord {
    private final String recordID;
    private final Patient patient;

    /**
     * Creates a clinical record and validates its required information.
     * @param recordID unique clinical record identifier
     * @param patient patient associated with the record
     * @throws IllegalArgumentException if the identifier or patient is invalid
     */
    public ClinicalRecord(String recordID, Patient patient) {
        Checks.text(recordID, "Clinical record ID");
        this.recordID = recordID;
        this.patient = Checks.required(patient, "Patient");
    }

    /** @return unique clinical record identifier */
    public String recordID() { return recordID; }

    /** @return patient associated with the record */
    public Patient patient() { return patient; }

    /**
     * Compares clinical records using their identifier and patient.
     * @param other object to compare
     * @return true if both records have the same identifier and patient
     */
    @Override public boolean equals(Object other) {
        return this == other || other instanceof ClinicalRecord that
                && recordID.equals(that.recordID) && patient.equals(that.patient);
    }

    /**
     * Returns a hash code based on the record identifier and patient.
     * @return hash code for this clinical record
     */
    @Override public int hashCode() { return Objects.hash(recordID, patient); }

}
