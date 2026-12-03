import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class MedicalSpecialityMapper extends AbstractMapper<MedicalSpeciality> {
    MedicalSpecialityMapper(MapperContext context) { super(context); }

    public MedicalSpeciality find(String id) { 
        return loadOne("SELECT * FROM MedicalSpeciality WHERE specialtyID = ?", id); 
    }

    public MedicalSpeciality findOrCreate(String name) {
        String valid = Checks.text(name, "Specialty");
        MedicalSpeciality found = loadOne("SELECT * FROM MedicalSpeciality WHERE specialtyName = ? COLLATE NOCASE", valid);
        if (found != null) return found;
        String id = id("SP");
        execute("INSERT INTO MedicalSpeciality VALUES (?, ?)", id, valid);
        return find(id);
    }
    
    public List<MedicalSpeciality> findAll() { return loadMany("SELECT * FROM MedicalSpeciality ORDER BY specialtyName"); }
    @Override protected MedicalSpeciality doLoad(ResultSet r) throws SQLException {
        String id = r.getString("specialtyID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new MedicalSpeciality(id, r.getString("specialtyName")); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading specialty", e); }
        });
    }
}
