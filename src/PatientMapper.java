import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class PatientMapper extends AbstractMapper<Patient> {
    PatientMapper(MapperContext context) { super(context); }

    public Patient find(String id) { 
        return loadOne("SELECT * FROM Patient WHERE patientID = ?", id); 
    }

    public Patient createPatient(Map<String, String> info, InsuranceInformation insurance) {
        String id = id("P");
        Patient candidate = new Patient(id, info.get("firstName"), info.get("lastName"),
                LocalDate.parse(info.get("dateOfBirth")), info.get("phoneNumber"), insurance);
        execute("INSERT INTO Patient VALUES (?, ?, ?, ?, ?, ?, ?)", id, candidate.getFirstName(), candidate.getLastName(),
                candidate.getDateOfBirth().toString(), candidate.getPhoneNumber(), insurance == null ? null : insurance.getInsuranceNumber(),
                insurance == null ? null : insurance.getInsuranceType());
        return find(id);
    }
    
    public List<Patient> findAll() { return loadMany("SELECT * FROM Patient ORDER BY patientID"); }
    @Override protected Patient doLoad(ResultSet r) throws SQLException {
        String id = r.getString("patientID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                String number = r.getString("insuranceNumber");
                InsuranceInformation insurance = number == null ? null : new InsuranceInformation(number, r.getString("insuranceType"));
                return new Patient(id, r.getString("firstName"), r.getString("lastName"), LocalDate.parse(r.getString("dateOfBirth")), r.getString("phoneNumber"), insurance);
            } catch (SQLException e) { throw DatabaseConnection.persistenceError("loading patient", e); }
        });
    }
}
