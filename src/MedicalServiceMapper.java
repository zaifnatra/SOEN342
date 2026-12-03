import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class MedicalServiceMapper extends AbstractMapper<MedicalService> {
    MedicalServiceMapper(MapperContext context) { super(context); }
    
    public MedicalService find(String serviceType) {
        return loadOne("SELECT * FROM MedicalService WHERE serviceID = ? OR serviceName = ? COLLATE NOCASE", serviceType, serviceType);
    }

    public List<MedicalService> findAll() { return loadMany("SELECT * FROM MedicalService ORDER BY serviceID"); }
    @Override protected MedicalService doLoad(ResultSet r) throws SQLException {
        String id = r.getString("serviceID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new MedicalService(id, r.getString("serviceName"), r.getInt("referralRequired") != 0); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading service", e); }
        });
    }
}
