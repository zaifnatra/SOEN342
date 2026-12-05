
/**
 * Represents a medical referral directed to a medical specialty
 * rather than a specific healthcare professional.
 */
public final class SpecialityReferral extends Referral {
    private final MedicalSpeciality targetSpeciality;

    /**
     * Creates a referral targeting a medical specialty.
     * @param referralID unique referral identifier
     * @param patient patient receiving the referral
     * @param referringProfessional professional issuing the referral
     * @param priority referral priority
     * @param clinicalReason clinical reason for the referral
     * @param targetSpeciality medical specialty targeted by the referral
     * @throws IllegalArgumentException if required information is invalid
     */
    public SpecialityReferral(String referralID, Patient patient, HealthcareProfessional referringProfessional,
                             String priority, String clinicalReason, MedicalSpeciality targetSpeciality) {
        super(referralID, patient, referringProfessional, priority, clinicalReason);
        this.targetSpeciality = Checks.required(targetSpeciality, "Target speciality");
    }

    /**
     * Indicates that this referral does not target a specific professional.
     * @return null because this is a specialty referral
     */
    @Override
    public HealthcareProfessional getTargetProfessional() {
        return null;
    }

    /**
     * Retrieves the medical specialty targeted by this referral.
     * @return target medical specialty
     */
    @Override
    public MedicalSpeciality getTargetSpeciality() {
        return targetSpeciality;
    }
}
