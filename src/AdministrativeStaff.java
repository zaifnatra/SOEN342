public record AdministrativeStaff(String staffID, String name) {
    public AdministrativeStaff {
        staffID = Checks.text(staffID, "Staff ID");
        name = Checks.text(name, "Staff name");
    }
    @Override public String toString() { return name; }
}
