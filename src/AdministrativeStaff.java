/** Represents an administrative staff member in the appointment tracking system. First logged in user.*/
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

    /** @return staff member's display name */
    @Override public String toString() { return name; }
}
