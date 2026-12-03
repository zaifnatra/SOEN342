import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens the local SQLite database and creates the initial schema. */
public final class DatabaseConnection {
    private final Path databasePath;
    private final String jdbcUrl;

    public DatabaseConnection() {
        this(Path.of("data", "clinic.db"));
    }

    public DatabaseConnection(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + this.databasePath;
    }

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
                statement.execute("INSERT OR IGNORE INTO MedicalService(serviceID, serviceName, referralRequired) VALUES ('MS1','General consultation',0), ('MS2','Specialist consultation',1)");
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not initialize SQLite database at "
                    + databasePath, exception);
        }
    }

    public static IllegalStateException persistenceError(String action, Exception cause) {
        return new IllegalStateException("SQLite " + action + " failed: " + cause.getMessage(), cause);
    }
}
