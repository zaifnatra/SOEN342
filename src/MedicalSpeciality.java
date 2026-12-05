
/**
 * Represents a medical specialty associated with healthcare professionals,
 * referrals and appointment availability searches.
 */
public final class MedicalSpeciality {
    // The identifier stays fixed when the specialty description changes.
    private final String specialtyID;
    private String specialtyName;

    /**
     * Creates a medical specialty with a unique identifier and name.
     * @param specialtyID unique specialty identifier
     * @param specialtyName name of the medical specialty
     * @throws IllegalArgumentException if required information is invalid
     */
    public MedicalSpeciality(String specialtyID, String specialtyName) {
        this.specialtyID = Checks.text(specialtyID, "Specialty ID");
        setSpecialtyName(specialtyName);
    }

    /** @return unique medical specialty identifier */
    public String getSpecialtyID() {
        return specialtyID;
    }

    /** @return medical specialty name */
    public String getSpecialtyName() {
        return specialtyName;
    }

    /**
     * Updates the medical specialty name.
     * @param specialtyName new specialty name
     * @throws IllegalArgumentException if the name is missing or blank
     */
    public void setSpecialtyName(String specialtyName) {
        this.specialtyName = Checks.text(specialtyName, "Specialty");
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares medical specialties using their identifiers.
     * @param other object to compare
     * @return true if both objects represent the same medical specialty
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof MedicalSpeciality that && specialtyID.equals(that.specialtyID);
    }

    /** @return hash code based on the specialty identifier */
    @Override
    public int hashCode() {
        return specialtyID.hashCode();
    }

    /** @return medical specialty name for display */
    @Override
    public String toString() {
        return specialtyName;
    }
}
