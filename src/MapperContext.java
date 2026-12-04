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
    public final ClinicalRecordMapper clinicalRecordMapper;
    public final ConsultationMapper consultationMapper;
    public final WaitlistEntryMapper waitlistEntryMapper;
    public final ResourceMapper resourceMapper;
    public final AdministrativeStaffMapper administrativeStaffMapper;

    public <T> T transaction(java.util.function.Supplier<T> work) {
        try { return connection.transaction(work); }
        finally { clearCaches(); }
    }

    void clearCaches() {
        for (AbstractMapper<?> mapper : java.util.List.of(medicalSpecialityMapper, patientMapper,
                healthcareProfessionalMapper, clinicLocationMapper, professionalScheduleMapper,
                medicalServiceMapper, availabilityMapper, referralMapper, appointmentMapper,
                clinicalRecordMapper, consultationMapper, waitlistEntryMapper, resourceMapper, administrativeStaffMapper)) mapper.clearCache();
    }

    public void log(String actor, String action, String recordID) {
        connection.read(db -> {
            try (var ps = db.prepareStatement("INSERT INTO ActivityLog(actor, action, recordID) VALUES (?, ?, ?)")) {
                ps.setString(1, actor); ps.setString(2, action); ps.setString(3, recordID);
                ps.executeUpdate();
            }
            return null;
        });
    }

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
        clinicalRecordMapper = new ClinicalRecordMapper(this);
        consultationMapper = new ConsultationMapper(this);
        waitlistEntryMapper = new WaitlistEntryMapper(this);
        resourceMapper = new ResourceMapper(this);
        administrativeStaffMapper = new AdministrativeStaffMapper(this);
    }
}
