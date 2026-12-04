import java.util.Map;

public class RegisterPatientController {
    private final PatientMapper patientMapper;

    public RegisterPatientController(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    public Patient registerPatient(Map<String, String> personalInformation, Map<String, String> insuranceInformation) {
        for (String field : new String[]{"firstName", "lastName", "dateOfBirth", "phoneNumber"}) {
            Checks.text(personalInformation.get(field), field);
        }
        InsuranceInformation insurance = insuranceInformation == null ? null : new InsuranceInformation(
                insuranceInformation.get("insuranceNumber"), insuranceInformation.get("insuranceType"));
        return patientMapper.context.transaction(() -> {
            Patient patient = patientMapper.createPatient(personalInformation, insurance);
            patient.setClinicalRecord(patientMapper.context.clinicalRecordMapper.findOrCreate(patient));
            return patient;
        });
    }
}
