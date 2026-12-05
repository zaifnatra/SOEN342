import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists healthcare professionals and their many-to-many specialty associations. */
public final class HealthcareProfessionalMapper extends AbstractMapper<HealthcareProfessional> {
    HealthcareProfessionalMapper(MapperContext context) { super(context); }

        /**
     * Finds a stored record by its persistent identifier.
     * @param id persistent identifier
     * @return matching object, or null if not found
     */
    public HealthcareProfessional find(String id) { return loadOne("SELECT * FROM HealthcareProfessional WHERE professionalID=?", id); }
      /**
     * Finds a professional by case-insensitive first and last name.
     * @param first first name
     * @param last last name
     * @return matching professional, or null if not found
     */
    public HealthcareProfessional findByName(String first, String last) {
        return loadOne("SELECT * FROM HealthcareProfessional WHERE firstName=? COLLATE NOCASE AND lastName=? COLLATE NOCASE", first.strip(), last.strip());
    }

       /**
     * Reuses a matching professional or creates a new one with the supplied specialties.
     * @param first first name
     * @param last last name
     * @param title professional title
     * @param specialty specialty or specialties
     * @param type professional type
     * @return existing or newly created professional
     * @throws IllegalArgumentException if existing professional details conflict or supplied details are invalid
     */
    public HealthcareProfessional findOrCreate(String first, String last, String title, MedicalSpeciality specialty, ProfessionalType type) {
        return findOrCreate(first, last, title, List.of(specialty), type);
    }

        /**
     * Reuses a matching professional or creates a new one with the supplied specialties.
     * @param first first name
     * @param last last name
     * @param title professional title
     * @param specialties specialty or specialties
     * @param type professional type
     * @return existing or newly created professional
     * @throws IllegalArgumentException if existing professional details conflict or supplied details are invalid
     */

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
        // Replace the association rows to reflect the complete current specialty set.
        execute("DELETE FROM Professional_Speciality WHERE professionalID=?", professional.getProfessionalID());
        for (MedicalSpeciality speciality : professional.getSpecialities().stream().distinct().toList())
            execute("INSERT INTO Professional_Speciality VALUES (?, ?)", professional.getProfessionalID(), speciality.getSpecialtyID());
    }

    /**
     * Updates a professional while preserving existing appointment referral validity.
     * @param id professional identifier
     * @param first first name
     * @param last last name
     * @param title professional title
     * @param specialty specialty or specialties
     * @param type professional type
     * @return updated professional
     * @throws IllegalArgumentException if the professional is missing, details are invalid, the name is duplicated or a referral would become invalid
     */

    public HealthcareProfessional update(String id, String first, String last, String title, MedicalSpeciality specialty, ProfessionalType type) {
        return update(id, first, last, title, List.of(specialty), type);
    }

       /**
     * Updates a professional while preserving existing appointment referral validity.
     * @param id professional identifier
     * @param first first name
     * @param last last name
     * @param title professional title
     * @param specialties specialty or specialties
     * @param type professional type
     * @return updated professional
     * @throws IllegalArgumentException if the professional is missing, details are invalid, the name is duplicated or a referral would become invalid
     */
    public HealthcareProfessional update(String id, String first, String last, String title, List<MedicalSpeciality> specialties, ProfessionalType type) {
        return context.transaction(() -> {
            Checks.required(find(id), "Professional");
            HealthcareProfessional candidate = new HealthcareProfessional(id, first, last, title, specialties, type);
            HealthcareProfessional duplicate = findByName(candidate.getFirstName(), candidate.getLastName());
            if (duplicate != null && !duplicate.getProfessionalID().equals(id))
                throw new IllegalArgumentException("Another professional has this name.");
                // Reject changes that would invalidate referrals attached to existing appointments.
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

       /**
     * Retrieves all stored records.
     * @return list of stored objects
     */
    public List<HealthcareProfessional> findAll() { return loadMany("SELECT * FROM HealthcareProfessional ORDER BY lastName, firstName"); }
    @Override protected HealthcareProfessional doLoad(ResultSet r) throws SQLException {
        String id = r.getString("professionalID");
        List<MedicalSpeciality> specialties = context.medicalSpecialityMapper.loadMany(
                "SELECT s.* FROM MedicalSpeciality s JOIN Professional_Speciality p ON p.specialityID=s.specialtyID WHERE p.professionalID=? ORDER BY s.specialtyName", id);
        return new HealthcareProfessional(id, r.getString("firstName"), r.getString("lastName"), r.getString("title"), specialties,
                ProfessionalType.valueOf(r.getString("type")));
    }
}
