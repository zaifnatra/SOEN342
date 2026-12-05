
import java.util.Objects;

/**
 * Represents a patient's insurance information, including
 * the insurance number and insurance type.
 */
public final class InsuranceInformation {
    private String insuranceNumber;
    private String insuranceType;

    /**
     * Creates insurance information with the supplied number and type.
     * @param insuranceNumber insurance identification number
     * @param insuranceType type of insurance coverage
     * @throws IllegalArgumentException if required information is invalid
     */
    public InsuranceInformation(String insuranceNumber, String insuranceType) {
        setInsuranceNumber(insuranceNumber);
        setInsuranceType(insuranceType);
    }

    /** @return insurance identification number */
    public String getInsuranceNumber() {
        return insuranceNumber;
    }

    /**
     * Updates the insurance number.
     * @param insuranceNumber new insurance number
     * @throws IllegalArgumentException if the number is missing or blank
     */
    public void setInsuranceNumber(String insuranceNumber) {
        this.insuranceNumber = Checks.text(insuranceNumber, "Insurance number");
    }

    /** @return type of insurance coverage */
    public String getInsuranceType() {
        return insuranceType;
    }

    /**
     * Updates the insurance type.
     * @param insuranceType new insurance type
     * @throws IllegalArgumentException if the type is missing or blank
     */
    public void setInsuranceType(String insuranceType) {
        this.insuranceType = Checks.text(insuranceType, "Insurance type");
    }

    /**
     * Compares insurance information using its number and type.
     * @param other object to compare
     * @return true if both insurance values are equal
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof InsuranceInformation that
                && insuranceNumber.equals(that.insuranceNumber) && insuranceType.equals(that.insuranceType);
    }

    /** @return hash code based on the insurance number and type */
    @Override
    public int hashCode() {
        return Objects.hash(insuranceNumber, insuranceType);
    }

    /** @return insurance number and type for display */
    @Override
    public String toString() {
        return "InsuranceInformation[insuranceNumber=" + insuranceNumber + ", insuranceType=" + insuranceType + "]";
    }
}
