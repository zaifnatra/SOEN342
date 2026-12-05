
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Persists professional and specialty referrals and reconstructs their domain subtypes. */
public class ReferralMapper extends AbstractMapper<Referral> {
    ReferralMapper() { super(null); }
    ReferralMapper(MapperContext context) { super(context); }

    /**
     * Finds a stored record by its persistent identifier.
     * @param id persistent identifier
     * @return matching object, or null if not found
     */
    public Referral find(String id) {
        return loadOne("SELECT * FROM Referral WHERE referralID = ?", id);
    }

    /**
     * Creates an approved referral with exactly one target.
     * @param patient patient receiving the referral
     * @param referring referring healthcare professional
     * @param priority referral priority
     * @param reason clinical reason
     * @param targetProfessional target professional, or null for a specialty referral
     * @param targetSpeciality target specialty, or null for a professional referral
     * @return new approved referral
     * @throws IllegalArgumentException if the target selection or referral details are invalid
     */
    public Referral newReferral(Patient patient, HealthcareProfessional referring, String priority, String reason,
                                HealthcareProfessional targetProfessional, MedicalSpeciality targetSpeciality) {
        if ((targetProfessional == null) == (targetSpeciality == null)) throw new IllegalArgumentException("Choose exactly one referral target.");
        String id = id("R");

        // Run domain validation before changing persistent state.
        Referral candidate = targetProfessional != null
                ? new ProfessionalReferral(id, patient, referring, priority, reason, targetProfessional)
                : new SpecialityReferral(id, patient, referring, priority, reason, targetSpeciality);
        execute("INSERT INTO Referral(referralID, patientID, referringProfessionalID, targetProfessionalID, targetSpecialtyID, priority, clinicalReason, status, referralType) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", id, patient.getPatientID(), referring.getProfessionalID(), targetProfessional == null ? null : targetProfessional.getProfessionalID(), targetSpeciality == null ? null : targetSpeciality.getSpecialtyID(), priority, reason, "approved", targetProfessional != null ? "professional" : "speciality");
        loadedObjects.put(id, candidate);
        return candidate;
    }

    /**
     * Retrieves all stored records.
     * @return list of stored objects
     */
    public List<Referral> findAll() {
        return loadMany("SELECT * FROM Referral ORDER BY referralID");
    }

    /** {@inheritDoc} */
    @Override protected Referral doLoad(ResultSet r) throws SQLException {
        String id = r.getString("referralID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                Patient patient = context.patientMapper.find(r.getString("patientID"));
                HealthcareProfessional referring = context.healthcareProfessionalMapper.find(r.getString("referringProfessionalID"));
                String targetID = r.getString("targetProfessionalID");
                String specialtyID = r.getString("targetSpecialtyID");

                // Reconstruct the concrete referral subtype from the stored target reference.
                Referral referral = targetID != null
                        ? new ProfessionalReferral(id, patient, referring, r.getString("priority"), r.getString("clinicalReason"), context.healthcareProfessionalMapper.find(targetID))
                        : new SpecialityReferral(id, patient, referring, r.getString("priority"), r.getString("clinicalReason"), context.medicalSpecialityMapper.find(specialtyID));
                referral.setStatus(r.getString("status")); return referral;
            } catch (SQLException e) { throw DatabaseConnection.persistenceError("loading referral", e); }
        });
    }
}
