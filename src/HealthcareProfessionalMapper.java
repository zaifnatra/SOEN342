import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class HealthcareProfessionalMapper extends AbstractMapper<HealthcareProfessional> {
    HealthcareProfessionalMapper(MapperContext context) { super(context); }

    public HealthcareProfessional find(String id) { 
        return loadOne("SELECT * FROM HealthcareProfessional WHERE professionalID = ?", id); 
    }
    
    public HealthcareProfessional findByName(String first, String last) {
        return loadOne("SELECT * FROM HealthcareProfessional WHERE firstName = ? COLLATE NOCASE AND lastName = ? COLLATE NOCASE", first.strip(), last.strip());
    }

    public HealthcareProfessional findOrCreate(String first, String last, String title, MedicalSpeciality specialty, ProfessionalType type) {
        HealthcareProfessional candidate = new HealthcareProfessional("candidate", first, last, title, specialty, type);
        HealthcareProfessional existing = findByName(candidate.getFirstName(), candidate.getLastName());
        if (existing != null) {
            if (!existing.getTitle().equalsIgnoreCase(candidate.getTitle()) || !existing.getSpeciality().equals(specialty) || existing.getType() != type)
                throw new IllegalArgumentException("This professional's name already has different title/type/specialty details.");
            return existing;
        }
        String id = id("HP");
        execute("INSERT INTO HealthcareProfessional VALUES (?, ?, ?, ?, ?, ?)", id, candidate.getFirstName(), candidate.getLastName(), candidate.getTitle(), specialty.getSpecialtyID(), type.name());
        return find(id);
    }

    public List<HealthcareProfessional> findAll() { return loadMany("SELECT * FROM HealthcareProfessional ORDER BY lastName, firstName"); }
    @Override protected HealthcareProfessional doLoad(ResultSet r) throws SQLException {
        String id = r.getString("professionalID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new HealthcareProfessional(id, r.getString("firstName"), r.getString("lastName"), r.getString("title"),
                    context.medicalSpecialityMapper.find(r.getString("specialtyID")), ProfessionalType.valueOf(r.getString("type"))); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading professional", e); }
        });
    }
}
