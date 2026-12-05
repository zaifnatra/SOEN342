
/**
 * Abstract representation of a medical referral issued by a healthcare
 * professional for a patient.
 * A referral targets either a specific professional or a medical specialty.
 */
public abstract class Referral {
    private final String referralID;
    private final Patient patient;
    private final HealthcareProfessional referringProfessional;
    private String priority;
    private String status = "approved";
    private String clinicalReason;

    /**
     * Initializes the information shared by all referral types.
     * New referrals have an approved status by default.
     *
     * @param referralID unique referral identifier
     * @param patient patient receiving the referral
     * @param referringProfessional professional issuing the referral
     * @param priority referral priority
     * @param clinicalReason clinical reason for the referral
     * @throws IllegalArgumentException if required information is invalid
     */
    protected Referral(String referralID, Patient patient, HealthcareProfessional referringProfessional,
                       String priority, String clinicalReason) {
        this.referralID = Checks.text(referralID, "Referral ID");
        this.patient = Checks.required(patient, "Patient");
        this.referringProfessional = Checks.required(referringProfessional, "Referring professional");
        setPriority(priority);
        setClinicalReason(clinicalReason);
    }

    /** @return unique referral identifier */
    public String getReferralID() {
        return referralID;
    }

    /** @return patient associated with the referral */
    public Patient getPatient() {
        return patient;
    }

    /** @return healthcare professional who issued the referral */
    public HealthcareProfessional getReferringProfessional() {
        return referringProfessional;
    }

    /** @return referral priority */
    public String getPriority() {
        return priority;
    }

    /**
     * Updates the referral priority.
     * @param priority new referral priority
     * @throws IllegalArgumentException if the priority is missing or blank
     */
    public void setPriority(String priority) {
        this.priority = Checks.text(priority, "Priority");
    }

    /** @return clinical reason for the referral */
    public String getClinicalReason() {
        return clinicalReason;
    }

    /**
     * Updates the clinical reason for the referral.
     * @param clinicalReason new clinical reason
     * @throws IllegalArgumentException if the reason is missing or blank
     */
    public void setClinicalReason(String clinicalReason) {
        this.clinicalReason = Checks.text(clinicalReason, "Clinical reason");
    }

    // The target of the other referral kind is absent.
    /**
     * Retrieves the specific professional targeted by the referral.
     * @return target professional, or null for a specialty referral
     */
    public abstract HealthcareProfessional getTargetProfessional();

    /**
     * Retrieves the medical specialty targeted by the referral.
     * @return target specialty, or null for a professional referral
     */
    public abstract MedicalSpeciality getTargetSpeciality();

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares referrals using their persistent identifiers.
     * @param other object to compare
     * @return true if both objects represent the same referral
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Referral that && referralID.equals(that.referralID);
    }

    /** @return hash code based on the referral identifier */
    @Override
    public int hashCode() {
        return referralID.hashCode();
    }

    /** @return current referral status */
    public String getStatus() {
        return status;
    }

    /**
     * Updates the referral status.
     * @param status new referral status
     * @throws IllegalArgumentException if the status is missing or blank
     */
    public void setStatus(String status) {
        this.status = Checks.text(status, "Referral status");
    }

    /**
     * Checks whether the referral matches the requested patient
     * and healthcare professional or their specialty.
     * This method does not independently validate referral status
     * or medical service requirements.
     *
     * @param requestedPatient patient requesting the appointment
     * @param professional professional requested for the appointment
     * @param service requested medical service, currently unused by this check
     * @return true if the patient and referral target match
     */
    public boolean isValidFor(Patient requestedPatient, HealthcareProfessional professional, MedicalService service) {
        return patient.equals(requestedPatient) && (professional.equals(getTargetProfessional())
                || professional.hasSpeciality(getTargetSpeciality()));
    }

    /**
     * Returns a readable referral summary.
     * @return referral identifier, patient name, target and status
     */
    @Override
    public String toString() {
        String target = getTargetProfessional() == null
                ? getTargetSpeciality().getSpecialtyName() : getTargetProfessional().getName();
        return referralID + " | " + patient.getFirstName() + " " + patient.getLastName() + " → " + target + " | " + getStatus();
    }
}
