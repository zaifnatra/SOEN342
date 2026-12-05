
import java.sql.ResultSet;
import java.sql.SQLException;

/** Persists clinical records and associates them with their corresponding patients. */
public final class ClinicalRecordMapper extends AbstractMapper<ClinicalRecord> {
    ClinicalRecordMapper(MapperContext context) { super(context); }

    /**
     * Finds a clinical record by its identifier.
     * @param id clinical record identifier
     * @return matching clinical record, or null if not found
     */
    public ClinicalRecord find(String id) {
        return loadOne("SELECT * FROM ClinicalRecord WHERE recordID=?", id);
    }

    /**
     * Retrieves the clinical record associated with a patient.
     * @param patientID patient identifier
     * @return the patient's clinical record, or null if not found
     */
    public ClinicalRecord findForPatient(String patientID) {
        return loadOne("SELECT * FROM ClinicalRecord WHERE patientID=?", patientID);
    }

    /**
     * Retrieves an existing clinical record or creates one for the patient.
     * @param patient patient associated with the clinical record
     * @return existing or newly created clinical record
     */
    public ClinicalRecord findOrCreate(Patient patient) {
        // Preserve the one-to-one relationship between a patient and a clinical record.
        execute("INSERT OR IGNORE INTO ClinicalRecord VALUES (?, ?)", id("CR"), patient.getPatientID());
        return loadOne("SELECT * FROM ClinicalRecord WHERE patientID=?", patient.getPatientID());
    }

    /** {@inheritDoc} */
    @Override protected ClinicalRecord doLoad(ResultSet row) throws SQLException {
        return new ClinicalRecord(row.getString("recordID"), context.patientMapper.find(row.getString("patientID")));
    }
}
