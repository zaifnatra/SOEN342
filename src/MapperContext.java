/** Shared wiring for mappers that resolve each other's foreign-key references. */
public final class MapperContext {
    public final DatabaseConnection connection;
    public final MedicalSpecialityMapper medicalSpecialityMapper;
    public final PatientMapper patientMapper;
    public final HealthcareProfessionalMapper healthcareProfessionalMapper;
    public final ClinicLocationMapper clinicLocationMapper;
    public final ProfessionalScheduleMapper professionalScheduleMapper;
    public final MedicalServiceMapper medicalServiceMapper;
    public final AvailabilityMapper availabilityMapper;
    public final ReferralMapper referralMapper;
    public final AppointmentMapper appointmentMapper;

    public MapperContext() {
        this(new DatabaseConnection());
    }

    public MapperContext(java.nio.file.Path databasePath) {
        this(new DatabaseConnection(databasePath));
    }

    public MapperContext(DatabaseConnection connection) {
        this.connection = connection;
        connection.initSchema();
        medicalSpecialityMapper = new MedicalSpecialityMapper(this);
        patientMapper = new PatientMapper(this);
        healthcareProfessionalMapper = new HealthcareProfessionalMapper(this);
        clinicLocationMapper = new ClinicLocationMapper(this);
        professionalScheduleMapper = new ProfessionalScheduleMapper(this);
        medicalServiceMapper = new MedicalServiceMapper(this);
        availabilityMapper = new AvailabilityMapper(this);
        referralMapper = new ReferralMapper(this);
        appointmentMapper = new AppointmentMapper(this);
    }
}
