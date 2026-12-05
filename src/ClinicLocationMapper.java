
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists clinic locations and prevents duplicate location records. */
public final class ClinicLocationMapper extends AbstractMapper<ClinicLocation> {
    ClinicLocationMapper(MapperContext context) { super(context); }

    /**
     * Finds a clinic location by its identifier.
     * @param id clinic location identifier
     * @return matching clinic location, or null if not found
     */
    public ClinicLocation find(String id) { 
        return loadOne("SELECT * FROM ClinicLocation WHERE locationID = ?", id); 
    }

    /**
     * Retrieves an existing clinic location or creates a new one.
     * @param address clinic name or address
     * @return existing or newly created clinic location
     * @throws IllegalArgumentException if the address is invalid
     */
    public ClinicLocation findOrCreate(String address) {
        String valid = Checks.text(address, "Clinic name/address");

        // Reuse existing clinic locations regardless of capitalization.
        ClinicLocation found = loadOne("SELECT * FROM ClinicLocation WHERE address = ? COLLATE NOCASE", valid);
        if (found != null) return found;
        String id = id("CL"); execute("INSERT INTO ClinicLocation VALUES (?, ?)", id, valid); return find(id);
    }

    /**
     * Retrieves all clinic locations ordered by address.
     * @return list of stored clinic locations
     */
    public List<ClinicLocation> findAll() { return loadMany("SELECT * FROM ClinicLocation ORDER BY address"); }

    /** {@inheritDoc} */
    @Override protected ClinicLocation doLoad(ResultSet r) throws SQLException {
        String id = r.getString("locationID");

        // Maintain object identity by reusing previously loaded clinic locations.
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new ClinicLocation(id, r.getString("address")); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading clinic", e); }
        });
    }
}
