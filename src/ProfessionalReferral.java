
/**
 * Represents a medical referral directed to a specific
 * healthcare professional rather than a medical specialty.
 */
public final class ProfessionalReferral extends Referral {
    private final HealthcareProfessional targetProfessional;

    /**
     * Creates a referral targeting a specific healthcare professional.
     * @param referralID unique referral identifier
     * @param patient patient receiving the referral
     * @param referringProfessional professional issuing the referral
     * @param priority referral priority
     * @param clinicalReason clinical reason for the referral
     * @param targetProfessional professional receiving the referral
     * @throws IllegalArgumentException if required information is invalid
     */
    public ProfessionalReferral(String referralID, Patient patient, HealthcareProfessional referringProfessional,
                                String priority, String clinicalReason, HealthcareProfessional targetProfessional) {
        super(referralID, patient, referringProfessional, priority, clinicalReason);
        this.targetProfessional = Checks.required(targetProfessional, "Target professional");
    }

    /**
     * Retrieves the professional targeted by this referral.
     * @return target healthcare professional
     */
    @Override
    public HealthcareProfessional getTargetProfessional() {
        return targetProfessional;
    }

    /**
     * Indicates that this referral does not target a specialty.
     * @return null because this is a professional referral
     */
    @Override
    public MedicalSpeciality getTargetSpeciality() {
        return null;
    }
}
