import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class HealthcareProfessionalMapper extends AbstractMapper<HealthcareProfessional> {
    HealthcareProfessionalMapper(MapperContext context) { super(context); }
    public HealthcareProfessional find(String id) { return loadOne("SELECT * FROM HealthcareProfessional WHERE professionalID=?", id); }
    public HealthcareProfessional findByName(String first, String last) {
        return loadOne("SELECT * FROM HealthcareProfessional WHERE firstName=? COLLATE NOCASE AND lastName=? COLLATE NOCASE", first.strip(), last.strip());
    }
    public HealthcareProfessional findOrCreate(String first, String last, String title, MedicalSpeciality specialty, ProfessionalType type) {
        return findOrCreate(first, last, title, List.of(specialty), type);
    }
    public HealthcareProfessional findOrCreate(String first, String last, String title, List<MedicalSpeciality> specialties, ProfessionalType type) {
        HealthcareProfessional candidate = new HealthcareProfessional(id("HP"), first, last, title, specialties, type);
        HealthcareProfessional existing = findByName(candidate.getFirstName(), candidate.getLastName());
        if (existing != null) {
            if (!existing.getTitle().equalsIgnoreCase(candidate.getTitle()) || existing.getType() != type
                    || !new java.util.HashSet<>(existing.getSpecialities()).equals(new java.util.HashSet<>(specialties)))
                throw new IllegalArgumentException("This professional already has different title/type/specialty details.");
            return existing;
        }
        return context.transaction(() -> {
            execute("INSERT INTO HealthcareProfessional VALUES (?, ?, ?, ?, ?)", candidate.getProfessionalID(),
                    candidate.getFirstName(), candidate.getLastName(), candidate.getTitle(), type.name());
            saveSpecialities(candidate);
            return find(candidate.getProfessionalID());
        });
    }
    private void saveSpecialities(HealthcareProfessional professional) {
        execute("DELETE FROM Professional_Speciality WHERE professionalID=?", professional.getProfessionalID());
        for (MedicalSpeciality speciality : professional.getSpecialities().stream().distinct().toList())
            execute("INSERT INTO Professional_Speciality VALUES (?, ?)", professional.getProfessionalID(), speciality.getSpecialtyID());
    }
    public HealthcareProfessional update(String id, String first, String last, String title, MedicalSpeciality specialty, ProfessionalType type) {
        return update(id, first, last, title, List.of(specialty), type);
    }
    public HealthcareProfessional update(String id, String first, String last, String title, List<MedicalSpeciality> specialties, ProfessionalType type) {
        return context.transaction(() -> {
            Checks.required(find(id), "Professional");
            HealthcareProfessional candidate = new HealthcareProfessional(id, first, last, title, specialties, type);
            HealthcareProfessional duplicate = findByName(candidate.getFirstName(), candidate.getLastName());
            if (duplicate != null && !duplicate.getProfessionalID().equals(id))
                throw new IllegalArgumentException("Another professional has this name.");
            for (Appointment a : context.appointmentMapper.findAll()) {
                if (a.getProfessional().getProfessionalID().equals(id) && a.getReferral() != null
                        && !a.getReferral().isValidFor(a.getPatient(), candidate, a.getService()))
                    throw new IllegalArgumentException("This specialty change would invalidate an existing appointment referral.");
            }
            execute("UPDATE HealthcareProfessional SET firstName=?, lastName=?, title=?, type=? WHERE professionalID=?",
                    candidate.getFirstName(), candidate.getLastName(), candidate.getTitle(), type.name(), id);
            saveSpecialities(candidate);
            context.clearCaches();
            return find(id);
        });
    }
    public List<HealthcareProfessional> findAll() { return loadMany("SELECT * FROM HealthcareProfessional ORDER BY lastName, firstName"); }
    @Override protected HealthcareProfessional doLoad(ResultSet r) throws SQLException {
        String id = r.getString("professionalID");
        List<MedicalSpeciality> specialties = context.medicalSpecialityMapper.loadMany(
                "SELECT s.* FROM MedicalSpeciality s JOIN Professional_Speciality p ON p.specialityID=s.specialtyID WHERE p.professionalID=? ORDER BY s.specialtyName", id);
        return new HealthcareProfessional(id, r.getString("firstName"), r.getString("lastName"), r.getString("title"), specialties,
                ProfessionalType.valueOf(r.getString("type")));
    }
}
