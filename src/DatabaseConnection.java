import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens the local SQLite database and creates the initial schema. */
public final class DatabaseConnection {
    // Keep the actice transaction connected scoped to the calling thread
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();
    private final Path databasePath;
    private final String jdbcUrl;

    /** Uses the default persistent database */
    public DatabaseConnection() {
        this(Path.of("data", "clinic.db"));
    }

    /**
     * Configures a SQLite database at the supplied path.
     * @param databasePath location of the database file
     */

    public DatabaseConnection(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + this.databasePath;
    }

    /**
     * Opens a JDBC connection with foreign-key enforcement enabled.
     * @return open connection, which the caller must close
     * @throws SQLException if opening or configuring the connection fails
     */
    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            return connection;
        } catch (SQLException exception) {
            connection.close();
            throw exception;
        }
    }


    /**
     * Represents JDBC work that may throw a checked SQL exception.
     * @param <T> result type
     */
    @FunctionalInterface
    public interface SqlWork<T> { T apply(Connection db) throws SQLException; }
 
    /**
     * Executes JDBC work using the active transaction connection, if present.
     * Otherwise opens and closes a separate connection for the operation.
     * @param <T> result type
     * @param work JDBC operation to execute
     * @return operation result
     * @throws IllegalStateException if a SQL operation fails
     */
    public <T> T read(SqlWork<T> work) {
        try {
            Connection current = transactionConnection.get();
            if (current != null) return work.apply(current);
            try (Connection db = getConnection()) { return work.apply(db); }
        } catch (SQLException e) { throw persistenceError("operation", e); }
    }

    /**
     * Runs work in a transaction, committing on success and rolling back on failure.
     * Nested calls reuse the outer transaction rather than committing independently.
     * @param <T> result type
     * @param work operations to execute together
     * @return result of the supplied work
     * @throws IllegalStateException if a JDBC transaction operation fails
     */
    public <T> T transaction(java.util.function.Supplier<T> work) {
        if (transactionConnection.get() != null) return work.get();
        try (Connection db = getConnection()) {
            db.setAutoCommit(false);
            transactionConnection.set(db);
            try {
                T result = work.get();
                db.commit();
                return result;
            } catch (RuntimeException | SQLException e) {
                db.rollback();
                throw e;
            } finally { transactionConnection.remove(); }
        } catch (SQLException e) { throw persistenceError("transaction", e); }
    }
    
    /**
     * Creates missing tables, seeds default services and applies schema migrations.
     * Also creates clinical records for existing patients who lack one.
     * @throws IllegalStateException if database initialization fails
     */
    public void initSchema() {
        try {
            Files.createDirectories(databasePath.getParent());
            try (Connection connection = getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS Patient (
                            patientID TEXT PRIMARY KEY,
                            firstName TEXT NOT NULL,
                            lastName TEXT NOT NULL,
                            dateOfBirth TEXT NOT NULL,
                            phoneNumber TEXT NOT NULL,
                            insuranceNumber TEXT,
                            insuranceType TEXT
                        )
                        """);
                statement.execute("CREATE TABLE IF NOT EXISTS MedicalSpeciality (specialtyID TEXT PRIMARY KEY, specialtyName TEXT NOT NULL UNIQUE COLLATE NOCASE)");
                statement.execute("CREATE TABLE IF NOT EXISTS HealthcareProfessional (professionalID TEXT PRIMARY KEY, firstName TEXT NOT NULL, lastName TEXT NOT NULL, title TEXT NOT NULL, specialtyID TEXT NOT NULL REFERENCES MedicalSpeciality(specialtyID), type TEXT NOT NULL, UNIQUE(firstName, lastName))");
                statement.execute("CREATE TABLE IF NOT EXISTS ClinicLocation (locationID TEXT PRIMARY KEY, address TEXT NOT NULL UNIQUE COLLATE NOCASE)");
                statement.execute("CREATE TABLE IF NOT EXISTS Professional_Schedule (scheduleID TEXT PRIMARY KEY, professionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), locationID TEXT NOT NULL REFERENCES ClinicLocation(locationID), UNIQUE(professionalID, locationID))");
                statement.execute("CREATE TABLE IF NOT EXISTS MedicalService (serviceID TEXT PRIMARY KEY, serviceName TEXT NOT NULL UNIQUE COLLATE NOCASE, referralRequired INTEGER NOT NULL CHECK(referralRequired IN (0,1)))");
                statement.execute("CREATE TABLE IF NOT EXISTS Availability (availabilityID TEXT PRIMARY KEY, scheduleID TEXT NOT NULL REFERENCES Professional_Schedule(scheduleID), date TEXT NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, CHECK(startTime < endTime), UNIQUE(scheduleID, date, startTime, endTime))");
                statement.execute("CREATE TABLE IF NOT EXISTS Referral (referralID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), referringProfessionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), targetProfessionalID TEXT REFERENCES HealthcareProfessional(professionalID), targetSpecialtyID TEXT REFERENCES MedicalSpeciality(specialtyID), priority TEXT NOT NULL, clinicalReason TEXT NOT NULL, status TEXT NOT NULL, CHECK((targetProfessionalID IS NOT NULL) != (targetSpecialtyID IS NOT NULL)))");
                statement.execute("CREATE TABLE IF NOT EXISTS Appointment (appointmentID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), professionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), locationID TEXT NOT NULL REFERENCES ClinicLocation(locationID), serviceID TEXT NOT NULL REFERENCES MedicalService(serviceID), availabilityID TEXT NOT NULL REFERENCES Availability(availabilityID), referralID TEXT REFERENCES Referral(referralID), status TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS Resource (resourceID TEXT PRIMARY KEY, resourceName TEXT NOT NULL UNIQUE COLLATE NOCASE, resourceType TEXT NOT NULL)");
                try (var version = statement.executeQuery("PRAGMA user_version")) {
                    if (version.next() && version.getInt(1) == 0) {
                        try (Statement legacy = connection.createStatement()) {
                            legacy.execute("CREATE TABLE IF NOT EXISTS ResourceAvailability (resourceID TEXT NOT NULL REFERENCES Resource(resourceID), date TEXT NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, CHECK(startTime < endTime), PRIMARY KEY(resourceID, date, startTime, endTime))");
                        }
                    }
                }
                statement.execute("CREATE TABLE IF NOT EXISTS Service_Resource (serviceID TEXT NOT NULL REFERENCES MedicalService(serviceID), resourceID TEXT NOT NULL REFERENCES Resource(resourceID), PRIMARY KEY(serviceID, resourceID))");
                statement.execute("CREATE TABLE IF NOT EXISTS Appointment_Resource (appointmentID TEXT NOT NULL REFERENCES Appointment(appointmentID), resourceID TEXT NOT NULL REFERENCES Resource(resourceID), PRIMARY KEY(appointmentID, resourceID))");
                statement.execute("CREATE TABLE IF NOT EXISTS ClinicalRecord (recordID TEXT PRIMARY KEY, patientID TEXT NOT NULL UNIQUE REFERENCES Patient(patientID))");
                statement.execute("CREATE TABLE IF NOT EXISTS Consultation (consultationID TEXT PRIMARY KEY, appointmentID TEXT NOT NULL UNIQUE REFERENCES Appointment(appointmentID), recordID TEXT NOT NULL REFERENCES ClinicalRecord(recordID), observations TEXT NOT NULL, diagnoses TEXT NOT NULL, treatmentRecommendation TEXT NOT NULL, followUpRequirements TEXT NOT NULL, additionalInformation TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS WaitlistEntry (entryID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), professionalID TEXT REFERENCES HealthcareProfessional(professionalID), specialityID TEXT REFERENCES MedicalSpeciality(specialtyID), entryType TEXT NOT NULL, priority INTEGER NOT NULL CHECK(priority BETWEEN 1 AND 3), status TEXT NOT NULL, dateFrom TEXT NOT NULL, dateTo TEXT NOT NULL, CHECK(dateFrom <= dateTo))");
                statement.execute("CREATE TABLE IF NOT EXISTS PatientArrival (appointmentID TEXT PRIMARY KEY REFERENCES Appointment(appointmentID), arrivedAt TEXT NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS ActivityLog (activityID INTEGER PRIMARY KEY, actor TEXT NOT NULL, action TEXT NOT NULL, recordID TEXT NOT NULL, recordedAt TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)");
                statement.execute("INSERT OR IGNORE INTO MedicalService(serviceID, serviceName, referralRequired) VALUES ('MS1','General consultation',0), ('MS2','Specialist consultation',1)");
                upgradeSchema(connection);
                removeAppointmentStaff(connection);
                statement.execute("INSERT OR IGNORE INTO ClinicalRecord(recordID, patientID) SELECT 'CR-' || lower(hex(randomblob(16))), patientID FROM Patient WHERE patientID NOT IN (SELECT patientID FROM ClinicalRecord)");
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not initialize SQLite database at "
                    + databasePath, exception);
        }
    }

    private void upgradeSchema(Connection db) throws SQLException {
        try (Statement s = db.createStatement(); var version = s.executeQuery("PRAGMA user_version")) {
            if (version.next() && version.getInt(1) >= 1) return;
        }
        try (Statement s = db.createStatement()) {
            // Rebuilding parent tables requires disabling FK enforcement outside the transaction.
            s.execute("PRAGMA foreign_keys=OFF");
            db.setAutoCommit(false);
            try {
                s.execute("CREATE TABLE AdministrativeStaff (staffID TEXT PRIMARY KEY, name TEXT NOT NULL)");
                s.execute("INSERT INTO AdministrativeStaff VALUES ('AS-demo', 'Demo staff')");
                s.execute("CREATE TABLE Professional_Speciality (professionalID TEXT NOT NULL REFERENCES HealthcareProfessional(professionalID), specialityID TEXT NOT NULL REFERENCES MedicalSpeciality(specialtyID), PRIMARY KEY(professionalID, specialityID))");
                s.execute("INSERT INTO Professional_Speciality SELECT professionalID, specialtyID FROM HealthcareProfessional");
                s.execute("CREATE TABLE Professional_new (professionalID TEXT PRIMARY KEY, firstName TEXT NOT NULL, lastName TEXT NOT NULL, title TEXT NOT NULL, type TEXT NOT NULL, UNIQUE(firstName, lastName))");
                s.execute("INSERT INTO Professional_new SELECT professionalID, firstName, lastName, title, type FROM HealthcareProfessional");
                s.execute("DROP TABLE HealthcareProfessional");
                s.execute("ALTER TABLE Professional_new RENAME TO HealthcareProfessional");
                s.execute("CREATE TABLE Availability_new (availabilityID TEXT PRIMARY KEY, scheduleID TEXT REFERENCES Professional_Schedule(scheduleID), resourceID TEXT REFERENCES Resource(resourceID), date TEXT NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, CHECK(startTime < endTime), CHECK((scheduleID IS NOT NULL) != (resourceID IS NOT NULL)), UNIQUE(scheduleID, date, startTime, endTime), UNIQUE(resourceID, date, startTime, endTime))");
                s.execute("INSERT INTO Availability_new SELECT availabilityID, scheduleID, NULL, date, startTime, endTime FROM Availability");
                s.execute("INSERT INTO Availability_new SELECT 'AV-' || lower(hex(randomblob(16))), NULL, resourceID, date, startTime, endTime FROM ResourceAvailability");
                s.execute("DROP TABLE Availability");
                s.execute("ALTER TABLE Availability_new RENAME TO Availability");
                s.execute("DROP TABLE ResourceAvailability");
                s.execute("ALTER TABLE Appointment ADD COLUMN staffID TEXT REFERENCES AdministrativeStaff(staffID)");
                s.execute("ALTER TABLE Referral ADD COLUMN referralType TEXT NOT NULL DEFAULT 'professional' CHECK(referralType IN ('professional','speciality'))");
                s.execute("UPDATE Referral SET referralType=CASE WHEN targetProfessionalID IS NULL THEN 'speciality' ELSE 'professional' END");
                s.execute("CREATE TABLE Waitlist_new (entryID TEXT PRIMARY KEY, patientID TEXT NOT NULL REFERENCES Patient(patientID), professionalID TEXT REFERENCES HealthcareProfessional(professionalID), specialityID TEXT REFERENCES MedicalSpeciality(specialtyID), staffID TEXT REFERENCES AdministrativeStaff(staffID), entryType TEXT NOT NULL, priority INTEGER NOT NULL CHECK(priority BETWEEN 1 AND 3), status TEXT NOT NULL, dateFrom TEXT, dateTo TEXT, CHECK((dateFrom IS NULL AND dateTo IS NULL) OR (dateFrom IS NOT NULL AND dateTo IS NOT NULL AND dateFrom <= dateTo)), CHECK((entryType='professional' AND professionalID IS NOT NULL AND specialityID IS NULL) OR (entryType='speciality' AND professionalID IS NULL AND specialityID IS NOT NULL) OR (entryType='date' AND professionalID IS NULL AND specialityID IS NULL AND dateFrom IS NOT NULL)))");
                s.execute("INSERT INTO Waitlist_new SELECT entryID, patientID, professionalID, specialityID, NULL, entryType, priority, status, dateFrom, dateTo FROM WaitlistEntry ORDER BY rowid");
                s.execute("DROP TABLE WaitlistEntry");
                s.execute("ALTER TABLE Waitlist_new RENAME TO WaitlistEntry");
                try (var violations = s.executeQuery("PRAGMA foreign_key_check")) {
                    if (violations.next()) throw new SQLException("Migration would break a foreign-key relationship.");
                }
                s.execute("PRAGMA user_version=1");
                db.commit();
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            } finally {
                db.setAutoCommit(true);
                s.execute("PRAGMA foreign_keys=ON");
            }
        }
    }

    // Removes the obsolete appointment-to-staff column.
    private void removeAppointmentStaff(Connection db) throws SQLException {
        try (Statement s = db.createStatement(); var version = s.executeQuery("PRAGMA user_version")) {
            if (version.next() && version.getInt(1) >= 2) return;
        }
        db.setAutoCommit(false);
        try (Statement s = db.createStatement()) {
            s.execute("ALTER TABLE Appointment DROP COLUMN staffID");
            s.execute("PRAGMA user_version=2");
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw e;
        } finally {
            db.setAutoCommit(true);
        }
    }

    /**
     * Wraps a persistence failure while retaining its original cause.
     * @param action description of the failed operation
     * @param cause original exception
     * @return exception describing the SQLite failure
     */
    public static IllegalStateException persistenceError(String action, Exception cause) {
        return new IllegalStateException("SQLite " + action + " failed: " + cause.getMessage(), cause);
    }
}
