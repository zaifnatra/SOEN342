import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class AdministrativeStaffMapper extends AbstractMapper<AdministrativeStaff> {
    AdministrativeStaffMapper(MapperContext context) { super(context); }
    public AdministrativeStaff find(String id) { return loadOne("SELECT * FROM AdministrativeStaff WHERE staffID=?", id); }
    public List<AdministrativeStaff> findAll() { return loadMany("SELECT * FROM AdministrativeStaff ORDER BY name"); }
    public AdministrativeStaff create(String name) {
        AdministrativeStaff staff = new AdministrativeStaff(id("AS"), name);
        execute("INSERT INTO AdministrativeStaff VALUES (?, ?)", staff.staffID(), staff.name());
        return staff;
    }
    @Override protected AdministrativeStaff doLoad(ResultSet r) throws SQLException {
        return new AdministrativeStaff(r.getString("staffID"), r.getString("name"));
    }
}
