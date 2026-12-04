import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ReferralMapper extends AbstractMapper<Referral> {
    ReferralMapper() { super(null); }
    ReferralMapper(MapperContext context) { super(context); }

    public Referral find(String id) { 
        return loadOne("SELECT * FROM Referral WHERE referralID = ?", id); 
    }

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

    public List<Referral> findAll() { 
        return loadMany("SELECT * FROM Referral ORDER BY referralID"); 
    }
    
    @Override protected Referral doLoad(ResultSet r) throws SQLException {
        String id = r.getString("referralID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                Patient patient = context.patientMapper.find(r.getString("patientID"));
                HealthcareProfessional referring = context.healthcareProfessionalMapper.find(r.getString("referringProfessionalID"));
                String targetID = r.getString("targetProfessionalID");
                String specialtyID = r.getString("targetSpecialtyID");
                Referral referral = targetID != null
                        ? new ProfessionalReferral(id, patient, referring, r.getString("priority"), r.getString("clinicalReason"), context.healthcareProfessionalMapper.find(targetID))
                        : new SpecialityReferral(id, patient, referring, r.getString("priority"), r.getString("clinicalReason"), context.medicalSpecialityMapper.find(specialtyID));
                referral.setStatus(r.getString("status")); return referral;
            } catch (SQLException e) { throw DatabaseConnection.persistenceError("loading referral", e); }
        });
    }
}
