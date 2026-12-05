
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Retrieves medical services and their associated referral requirements from persistent storage. */
public final class MedicalServiceMapper extends AbstractMapper<MedicalService> {
    MedicalServiceMapper(MapperContext context) { super(context); }

    /**
     * Finds a medical service by its identifier or case-insensitive name.
     * @param serviceType service identifier or service name
     * @return matching medical service, or null if not found
     */
    public MedicalService find(String serviceType) {
        return loadOne("SELECT * FROM MedicalService WHERE serviceID = ? OR serviceName = ? COLLATE NOCASE", serviceType, serviceType);
    }

    /**
     * Retrieves all medical services ordered by identifier.
     * @return list of stored medical services
     */
    public List<MedicalService> findAll() { return loadMany("SELECT * FROM MedicalService ORDER BY serviceID"); }

    @Override protected MedicalService doLoad(ResultSet r) throws SQLException {
        String id = r.getString("serviceID");

        // Reuse existing service objects through the Identity Map.
        return loadedObjects.computeIfAbsent(id, key -> {
            // Convert the stored integer referral requirement into a boolean.
            try { return new MedicalService(id, r.getString("serviceName"), r.getInt("referralRequired") != 0); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading service", e); }
        });
    }
}
