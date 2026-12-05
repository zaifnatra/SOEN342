import java.sql.ResultSet;
import java.sql.SQLException;

public final class ClinicalRecordMapper extends AbstractMapper<ClinicalRecord> {
    ClinicalRecordMapper(MapperContext context) { super(context); }

    public ClinicalRecord find(String id) {
        return loadOne("SELECT * FROM ClinicalRecord WHERE recordID=?", id);
    }

    public ClinicalRecord findForPatient(String patientID) {
        return loadOne("SELECT * FROM ClinicalRecord WHERE patientID=?", patientID);
    }

    public ClinicalRecord findOrCreate(Patient patient) {
        execute("INSERT OR IGNORE INTO ClinicalRecord VALUES (?, ?)", id("CR"), patient.getPatientID());
        return loadOne("SELECT * FROM ClinicalRecord WHERE patientID=?", patient.getPatientID());
    }

    @Override protected ClinicalRecord doLoad(ResultSet row) throws SQLException {
        return new ClinicalRecord(row.getString("recordID"), context.patientMapper.find(row.getString("patientID")));
    }
}
