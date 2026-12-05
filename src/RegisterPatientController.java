import java.util.Map;

/**
 * Coordinates patient registration, optional insurance information and
 * creation or retrieval of the patient's clinical record.
 */
public class RegisterPatientController {
    private final PatientMapper patientMapper;

    /**
     * Creates a registration controller backed by the patient mapper.
     *
     * @param patientMapper mapper used to persist patient information
     */

    public RegisterPatientController(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

     /**
     * Validates registration information and associates the registered patient
     * with a clinical record within the same transaction.
     *
     * @param personalInformation map containing firstName, lastName, dateOfBirth and phoneNumber
     * @param insuranceInformation map containing insuranceNumber and insuranceType, or null if unavailable
     * @return the registered patient with an associated clinical record
     * @throws IllegalArgumentException if required registration information is invalid
     */

    public Patient registerPatient(Map<String, String> personalInformation, Map<String, String> insuranceInformation) {
        for (String field : new String[]{"firstName", "lastName", "dateOfBirth", "phoneNumber"}) {
            Checks.text(personalInformation.get(field), field);
        }
        InsuranceInformation insurance = insuranceInformation == null ? null : new InsuranceInformation(
                insuranceInformation.get("insuranceNumber"), insuranceInformation.get("insuranceType"));
                // keep patient registration and clinical record creation in one transaction
                // so regisration does not leave a patient without a clinical record on failure 
        return patientMapper.context.transaction(() -> {
            Patient patient = patientMapper.createPatient(personalInformation, insurance);
            patient.setClinicalRecord(patientMapper.context.clinicalRecordMapper.findOrCreate(patient));
            return patient;
        });
    }
}
