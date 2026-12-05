
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists administrative staff records and reconstructs staff domain objects. */
public final class AdministrativeStaffMapper extends AbstractMapper<AdministrativeStaff> {
    AdministrativeStaffMapper(MapperContext context) { super(context); }

    /**
     * Finds an administrative staff member by their identifier.
     * @param id staff identifier
     * @return matching staff member, or null if not found
     */
    public AdministrativeStaff find(String id) { return loadOne("SELECT * FROM AdministrativeStaff WHERE staffID=?", id); }

    /**
     * Retrieves all administrative staff members ordered by name.
     * @return list of stored administrative staff members
     */
    public List<AdministrativeStaff> findAll() { return loadMany("SELECT * FROM AdministrativeStaff ORDER BY name"); }

    /**
     * Creates and persists a new administrative staff member.
     * @param name staff member's name
     * @return newly created administrative staff member
     */
    public AdministrativeStaff create(String name) {
        AdministrativeStaff staff = new AdministrativeStaff(id("AS"), name);
        execute("INSERT INTO AdministrativeStaff VALUES (?, ?)", staff.staffID(), staff.name());
        return staff;
    }

    /** {@inheritDoc} */
    @Override protected AdministrativeStaff doLoad(ResultSet r) throws SQLException {
        return new AdministrativeStaff(r.getString("staffID"), r.getString("name"));
    }
}
