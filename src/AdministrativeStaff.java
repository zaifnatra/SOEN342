
/**
 * Represents an administrative staff member in the appointment tracking system.
 *
 * @param staffID unique staff identifier
 * @param name staff member's name
 */
public record AdministrativeStaff(String staffID, String name) {

    /**
     * Creates an administrative staff record and validates the supplied information.
     * @throws IllegalArgumentException if the staff identifier or name is invalid
     */
    public AdministrativeStaff {
        staffID = Checks.text(staffID, "Staff ID");
        name = Checks.text(name, "Staff name");
    }

    /**
     * Returns the staff member's display name.
     * @return staff member's name
     */
    @Override public String toString() { return name; }
}
