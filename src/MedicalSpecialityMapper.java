
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists medical specialties and reconstructs specialty domain objects. */
public final class MedicalSpecialityMapper extends AbstractMapper<MedicalSpeciality> {
    MedicalSpecialityMapper(MapperContext context) { super(context); }

    /**
     * Finds a medical specialty by its identifier.
     * @param id specialty identifier
     * @return matching specialty, or null if not found
     */
    public MedicalSpeciality find(String id) { 
        return loadOne("SELECT * FROM MedicalSpeciality WHERE specialtyID = ?", id); 
    }

    /**
     * Retrieves an existing medical specialty or creates a new one.
     * @param name medical specialty name
     * @return existing or newly created medical specialty
     * @throws IllegalArgumentException if the specialty name is invalid
     */
    public MedicalSpeciality findOrCreate(String name) {
        String valid = Checks.text(name, "Specialty");

        // Prevent duplicate specialties caused by differences in capitalization.
        MedicalSpeciality found = loadOne("SELECT * FROM MedicalSpeciality WHERE specialtyName = ? COLLATE NOCASE", valid);
        if (found != null) return found;
        String id = id("SP");
        execute("INSERT INTO MedicalSpeciality VALUES (?, ?)", id, valid);
        return find(id);
    }

    /**
     * Retrieves all medical specialties ordered by name.
     * @return list of stored medical specialties
     */
    public List<MedicalSpeciality> findAll() { return loadMany("SELECT * FROM MedicalSpeciality ORDER BY specialtyName"); }

    /** {@inheritDoc} */
    @Override protected MedicalSpeciality doLoad(ResultSet r) throws SQLException {
        String id = r.getString("specialtyID");

        // Maintain object identity by reusing previously loaded specialty objects.
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new MedicalSpeciality(id, r.getString("specialtyName")); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading specialty", e); }
        });
    }
}
