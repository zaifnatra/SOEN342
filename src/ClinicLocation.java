
/**
 * Represents a clinic location where healthcare professionals
 * provide medical services.
 */
public final class ClinicLocation {
    // The identifier stays fixed when the clinic description changes.
    private final String locationID;
    private String address;

    /**
     * Creates a clinic location with a unique identifier and address.
     * @param locationID clinic location identifier
     * @param address clinic name or address
     * @throws IllegalArgumentException if required information is invalid
     */
    public ClinicLocation(String locationID, String address) {
        this.locationID = Checks.text(locationID, "Location ID");
        setAddress(address);
    }

    /** @return unique clinic location identifier */
    public String getLocationID() {
        return locationID;
    }

    /** @return clinic name or address */
    public String getAddress() {
        return address;
    }

    /**
     * Updates the clinic name or address.
     * @param address new clinic name or address
     * @throws IllegalArgumentException if the address is invalid
     */
    public void setAddress(String address) {
        this.address = Checks.text(address, "Clinic name/address");
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares clinic locations using their identifiers.
     * @param other object to compare
     * @return true if both objects represent the same clinic location
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ClinicLocation that && locationID.equals(that.locationID);
    }

    /** @return hash code based on the clinic location identifier */
    @Override
    public int hashCode() {
        return locationID.hashCode();
    }

    /** @return clinic name or address for display */
    @Override
    public String toString() {
        return address;
    }
}
