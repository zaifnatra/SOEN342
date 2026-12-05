import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Maps patient records and optional insurance information to domain objects. */
public final class PatientMapper extends AbstractMapper<Patient> {
    PatientMapper(MapperContext context) { super(context); }

    /**
     * Finds a stored record by its persistent identifier.
     * @param id persistent identifier
     * @return matching object, or null if not found
     */
    public Patient find(String id) { 
        return loadOne("SELECT * FROM Patient WHERE patientID = ?", id); 
    }

    /**
     * Validates and inserts a new patient.
     * @param info personal information containing firstName, lastName, dateOfBirth and phoneNumber
     * @param insurance optional insurance information
     * @return newly stored patient
     * @throws IllegalArgumentException if patient information is invalid
     */
    public Patient createPatient(Map<String, String> info, InsuranceInformation insurance) {
        String id = id("P");
        Patient candidate = new Patient(id, info.get("firstName"), info.get("lastName"),
                LocalDate.parse(info.get("dateOfBirth")), info.get("phoneNumber"), insurance);
        execute("INSERT INTO Patient VALUES (?, ?, ?, ?, ?, ?, ?)", id, candidate.getFirstName(), candidate.getLastName(),
                candidate.getDateOfBirth().toString(), candidate.getPhoneNumber(), insurance == null ? null : insurance.getInsuranceNumber(),
                insurance == null ? null : insurance.getInsuranceType());
        return find(id);
    }

    /**
     * Searches names, phone numbers, birth dates, identifiers and insurance numbers.
     * @param query nonblank search term
     * @return matching patients
     * @throws IllegalArgumentException if the search term is blank
     */
    public List<Patient> search(String query) {
        String term = Checks.text(query, "Search").toLowerCase(java.util.Locale.ROOT);
        return findAll().stream().filter(p -> p.getFirstName().toLowerCase(java.util.Locale.ROOT).contains(term)
                || p.getLastName().toLowerCase(java.util.Locale.ROOT).contains(term)
                || p.getPhoneNumber().contains(term) || p.getDateOfBirth().toString().equals(term)
                || p.getPatientID().equalsIgnoreCase(term)
                || (p.getInsuranceInformation() != null && p.getInsuranceInformation().getInsuranceNumber().equalsIgnoreCase(term))).toList();
    }

    /**
     * Retrieves all stored records.
     * @return list of stored objects
     */
    public List<Patient> findAll() { return loadMany("SELECT * FROM Patient ORDER BY patientID"); }
    @Override protected Patient doLoad(ResultSet r) throws SQLException {
        String id = r.getString("patientID");
        // Reuse the patient instance before attaching its clinical record.
        Patient patient = loadedObjects.computeIfAbsent(id, key -> {
            try {
                String number = r.getString("insuranceNumber");
                InsuranceInformation insurance = number == null ? null : new InsuranceInformation(number, r.getString("insuranceType"));
                return new Patient(id, r.getString("firstName"), r.getString("lastName"), LocalDate.parse(r.getString("dateOfBirth")), r.getString("phoneNumber"), insurance);
            } catch (SQLException e) { throw DatabaseConnection.persistenceError("loading patient", e); }
        });
        if (patient.getClinicalRecord() == null) {
            sql(db -> {
                try (ResultSet row = findRow(db, "SELECT recordID FROM ClinicalRecord WHERE patientID=?", id)) {
                    if (row.next()) patient.setClinicalRecord(new ClinicalRecord(row.getString("recordID"), patient));
                }
                return null;
            });
        }
        return patient;
    }
}
