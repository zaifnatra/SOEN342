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

    /**
     * Coordinates a transaction across mappers and clears their caches afterward.
     * @param <T> result type
     * @param work operations to execute together
     * @return result of the supplied work
     * @throws IllegalStateException if a JDBC transaction operation fails
     */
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
    /**
     * Records an application action in the persistent activity log.
     * @param actor identifier of the acting user
     * @param action description of the action
     * @param recordID identifier or label of the affected record
     * @throws IllegalStateException if the database operation fails
     */
    public void log(String actor, String action, String recordID) {
        connection.read(db -> {
            try (var ps = db.prepareStatement("INSERT INTO ActivityLog(actor, action, recordID) VALUES (?, ?, ?)")) {
                ps.setString(1, actor); ps.setString(2, action); ps.setString(3, recordID);
                ps.executeUpdate();
            }
            return null;
        });
    }

    /**
     * Initializes the mapper context using the default database.
     */
    public MapperContext() {
        this(new DatabaseConnection());
    }

    /**
     * Initializes the mapper context using a specified database file.
     * @param databasePath location of the SQLite database
     */
    public MapperContext(java.nio.file.Path databasePath) {
        this(new DatabaseConnection(databasePath));
    }
    
    /**
     * Initializes the schema and creates mappers sharing one connection manager.
     * @param connection shared database connection manager
     * @throws IllegalStateException if schema initialization fails
     */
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
