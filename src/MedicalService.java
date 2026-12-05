
/**
 * Represents a medical service that can be requested when booking
 * an appointment, including whether a referral is required.
 */
public final class MedicalService {
    // Identity and referral policy are fixed for this consultation type.
    private final String serviceID;
    private String serviceName;
    private final boolean referralRequired;

    /**
     * Creates a medical service with its referral requirement.
     * @param serviceID unique service identifier
     * @param serviceName name of the medical service
     * @param referralRequired whether a referral is required for booking
     * @throws IllegalArgumentException if required information is invalid
     */
    public MedicalService(String serviceID, String serviceName, boolean referralRequired) {
        this.serviceID = Checks.text(serviceID, "Service ID");
        setServiceName(serviceName);
        this.referralRequired = referralRequired;
    }

    /** @return unique medical service identifier */
    public String getServiceID() {
        return serviceID;
    }

    /** @return medical service name */
    public String getServiceName() {
        return serviceName;
    }

    /**
     * Updates the medical service name.
     * @param serviceName new service name
     * @throws IllegalArgumentException if the name is missing or blank
     */
    public void setServiceName(String serviceName) {
        this.serviceName = Checks.text(serviceName, "Service name");
    }

    /**
     * Determines whether booking this service requires a referral.
     * @return true if a referral is required
     */
    public boolean isReferralRequired() {
        return referralRequired;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares medical services using their identifiers.
     * @param other object to compare
     * @return true if both objects represent the same medical service
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof MedicalService that && serviceID.equals(that.serviceID);
    }

    /** @return hash code based on the service identifier */
    @Override
    public int hashCode() {
        return serviceID.hashCode();
    }

    /** @return service name and referral requirement for display */
    @Override
    public String toString() {
        return serviceName + (referralRequired ? " (referral required)" : " (no referral required)");
    }
}
