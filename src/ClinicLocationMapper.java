import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class ClinicLocationMapper extends AbstractMapper<ClinicLocation> {
    ClinicLocationMapper(MapperContext context) { super(context); }

    public ClinicLocation find(String id) { 
        return loadOne("SELECT * FROM ClinicLocation WHERE locationID = ?", id); 
    }

    public ClinicLocation findOrCreate(String address) {
        String valid = Checks.text(address, "Clinic name/address");
        ClinicLocation found = loadOne("SELECT * FROM ClinicLocation WHERE address = ? COLLATE NOCASE", valid);
        if (found != null) return found;
        String id = id("CL"); execute("INSERT INTO ClinicLocation VALUES (?, ?)", id, valid); return find(id);
    }

    public List<ClinicLocation> findAll() { return loadMany("SELECT * FROM ClinicLocation ORDER BY address"); }
    @Override protected ClinicLocation doLoad(ResultSet r) throws SQLException {
        String id = r.getString("locationID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new ClinicLocation(id, r.getString("address")); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading clinic", e); }
        });
    }
}
