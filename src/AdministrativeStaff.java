import java.util.Objects;

/** Represents an administrative staff member in the appointment tracking system. */
public final class AdministrativeStaff {
    private final String staffID;
    private final String name;

    /**
     * Creates an administrative staff member and validates the supplied information.
     * @param staffID unique staff identifier
     * @param name staff member's name
     * @throws IllegalArgumentException if the identifier or name is invalid
     */
    public AdministrativeStaff(String staffID, String name) {
        this.staffID = Checks.text(staffID, "Staff ID");
        this.name = Checks.text(name, "Staff name");
    }

    /** @return unique staff identifier */
    public String staffID() { return staffID; }

    /** @return staff member's name */
    public String name() { return name; }

    /**
     * Compares staff members using their identifier and name.
     * @param other object to compare
     * @return true if both objects have the same identifier and name
     */
    @Override public boolean equals(Object other) {
        return this == other || other instanceof AdministrativeStaff that
                && staffID.equals(that.staffID) && name.equals(that.name);
    }

    /**
     * Returns a hash code based on the staff identifier and name.
     * @return hash code for this staff member
     */
    @Override public int hashCode() { return Objects.hash(staffID, name); }

    /** @return staff member's display name */
    @Override public String toString() { return name; }
}
