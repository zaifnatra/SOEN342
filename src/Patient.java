
import java.time.LocalDate;

/**
 * Represents a registered patient, including personal information,
 * optional insurance information and an associated clinical record.
 */
public final class Patient {
    // The identifier stays fixed when personal information changes.
    private final String patientID;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private String phoneNumber;
    private InsuranceInformation insuranceInformation;
    private ClinicalRecord clinicalRecord;

    /**
     * Creates a patient and validates the required personal information.
     * @param patientID unique patient identifier
     * @param firstName patient's first name
     * @param lastName patient's last name
     * @param dateOfBirth patient's date of birth
     * @param phoneNumber patient's telephone number
     * @param insuranceInformation optional insurance information
     * @throws IllegalArgumentException if required information is invalid
     */
    public Patient(String patientID, String firstName, String lastName, LocalDate dateOfBirth, String phoneNumber,
                   InsuranceInformation insuranceInformation) {
        this.patientID = Checks.text(patientID, "Patient ID");
        setFirstName(firstName);
        setLastName(lastName);
        setDateOfBirth(dateOfBirth);
        setPhoneNumber(phoneNumber);
        setInsuranceInformation(insuranceInformation);
    }

    /** @return unique patient identifier */
    public String getPatientID() {
        return patientID;
    }

    /** @return patient's first name */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Updates the patient's first name.
     * @param firstName new first name
     */
    public void setFirstName(String firstName) {
        this.firstName = Checks.text(firstName, "First name");
    }

    /** @return patient's last name */
    public String getLastName() {
        return lastName;
    }

    /**
     * Updates the patient's last name.
     * @param lastName new last name
     */
    public void setLastName(String lastName) {
        this.lastName = Checks.text(lastName, "Last name");
    }

    /** @return patient's date of birth */
    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    /**
     * Updates the patient's date of birth.
     * @param dateOfBirth new date of birth
     * @throws IllegalArgumentException if the date is missing or in the future
     */
    public void setDateOfBirth(LocalDate dateOfBirth) {
        Checks.required(dateOfBirth, "Date of birth");
        if (dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth cannot be in the future.");
        }
        this.dateOfBirth = dateOfBirth;
    }

    /** @return patient's telephone number */
    public String getPhoneNumber() {
        return phoneNumber;
    }

    /**
     * Updates the patient's telephone number.
     * @param phoneNumber telephone number containing digits only
     * @throws IllegalArgumentException if the telephone number is invalid
     */
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = Checks.phoneNumber(phoneNumber);
    }

    /** @return insurance information, or null if not provided */
    public InsuranceInformation getInsuranceInformation() {
        return insuranceInformation;
    }

    /**
     * Updates the patient's optional insurance information.
     * @param insuranceInformation insurance information, or null
     */
    public void setInsuranceInformation(InsuranceInformation insuranceInformation) {
        this.insuranceInformation = insuranceInformation;
    }

    /** @return associated clinical record, or null if not assigned */
    public ClinicalRecord getClinicalRecord() { return clinicalRecord; }

    /**
     * Associates a clinical record with this patient.
     * @param record clinical record to associate
     * @throws IllegalArgumentException if the record is missing or belongs to another patient
     */
    public void setClinicalRecord(ClinicalRecord record) {
        Checks.required(record, "Clinical record");
        if (!equals(record.patient())) throw new IllegalArgumentException("Clinical record belongs to another patient.");
        clinicalRecord = record;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares patients using their persistent identifiers.
     * @param other object to compare
     * @return true if both objects represent the same patient
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Patient that && patientID.equals(that.patientID);
    }

    /** @return hash code based on the patient identifier */
    @Override
    public int hashCode() {
        return patientID.hashCode();
    }

    /** @return patient's full name and telephone number for display */
    @Override
    public String toString() {
        return firstName + " " + lastName + " | " + phoneNumber;
    }
}
