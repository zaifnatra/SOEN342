import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class SchemaAlignmentTest {
    @TempDir Path directory;

    @Test void upgradesPreviousDatabaseWithoutLosingRelationshipsOrRepeatingMigration() throws Exception {
        Path database = directory.resolve("legacy.db");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + database); var s = db.createStatement()) {
            for (String query : Files.readString(Path.of("tests/fixtures/clinic-v0.sql")).split(";"))
                if (!query.isBlank()) s.execute(query);
        }
        for (int restart = 0; restart < 2; restart++) {
            MapperContext m = new MapperContext(database);
            Appointment appointment = m.appointmentMapper.find("AP-old");
            assertEquals("P-old", appointment.getPatient().getPatientID());
            assertEquals("AV-old", appointment.getSlot().getAvailabilityID());
            assertEquals("R-old", appointment.getReferral().getReferralID());
            assertEquals("confirmed", appointment.getStatus());
            assertEquals("SP-old", appointment.getProfessional().getSpecialities().get(0).getSpecialtyID());
            assertEquals("Review in two weeks", m.consultationMapper.find("CO-old").followUpRequirements());
            assertEquals("CR-old", m.clinicalRecordMapper.findForPatient("P-old").recordID());
            assertEquals("W-old", m.waitlistEntryMapper.findWaiting().get(0).getEntryID());
            assertEquals(2, m.availabilityMapper.findAll().size());
            assertEquals(1, m.availabilityMapper.findProfessionalSlots().size());
            Resource resource = m.resourceMapper.find("RE-old");
            Availability period = m.availabilityMapper.findAll().stream().filter(a -> a.getResource() != null).findFirst().orElseThrow();
            assertEquals(resource, period.getResource());
            assertTrue(m.resourceMapper.hasReservationDuring(period));
            try (var db = m.connection.getConnection(); var s = db.createStatement()) {
                try (var rows = s.executeQuery("PRAGMA foreign_key_check")) { assertFalse(rows.next()); }
                try (var rows = s.executeQuery("SELECT name FROM sqlite_master WHERE name='ResourceAvailability'")) { assertFalse(rows.next()); }
                try (var rows = s.executeQuery("SELECT COUNT(*) FROM Appointment_Resource")) { rows.next(); assertEquals(1, rows.getInt(1)); }
            }
        }
    }

    @Test void removesAppointmentStaffFromExistingDatabaseWithoutLosingBookings() throws Exception {
        Path database = directory.resolve("staff-bookings.db");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + database); var s = db.createStatement()) {
            for (String query : Files.readString(Path.of("tests/fixtures/clinic-v0.sql")).split(";"))
                if (!query.isBlank()) s.execute(query);
        }
        MapperContext original = new MapperContext(database);
        try (var db = original.connection.getConnection(); var s = db.createStatement()) {
            s.execute("ALTER TABLE Appointment ADD COLUMN staffID TEXT REFERENCES AdministrativeStaff(staffID)");
            s.execute("UPDATE Appointment SET staffID='AS-demo'");
            s.execute("PRAGMA user_version=1");
        }
        for (int restart = 0; restart < 2; restart++) {
            MapperContext reopened = new MapperContext(database);
            Appointment booking = reopened.appointmentMapper.find("AP-old");
            assertEquals("P-old", booking.getPatient().getPatientID());
            assertEquals("AV-old", booking.getSlot().getAvailabilityID());
            assertEquals("R-old", booking.getReferral().getReferralID());
            assertEquals("confirmed", booking.getStatus());
            assertEquals("AP-old", reopened.consultationMapper.find("CO-old").appointment().getAppointmentID());
            assertNotNull(reopened.administrativeStaffMapper.find("AS-demo"));
            try (var db = reopened.connection.getConnection(); var s = db.createStatement()) {
                try (var rows = s.executeQuery("PRAGMA table_info(Appointment)")) {
                    while (rows.next()) assertNotEquals("staffID", rows.getString("name"));
                }
                try (var rows = s.executeQuery("PRAGMA foreign_key_check")) { assertFalse(rows.next()); }
                try (var rows = s.executeQuery("SELECT COUNT(*) FROM Appointment_Resource")) { rows.next(); assertEquals(1, rows.getInt(1)); }
            }
        }
    }

    @Test void multipleSpecialtiesSupportReferralsWaitlistsAndCsvRoundTrips() throws Exception {
        MapperContext m = new MapperContext(directory.resolve("clinic.db"));
        MedicalSpeciality heart = m.medicalSpecialityMapper.findOrCreate("Cardiology");
        MedicalSpeciality skin = m.medicalSpecialityMapper.findOrCreate("Dermatology");
        HealthcareProfessional professional = m.healthcareProfessionalMapper.findOrCreate("Alex", "One", "Dr", List.of(heart, skin), ProfessionalType.Specialist);
        Patient patient = patient(m);
        Availability slot = slot(m, professional, 9);
        Referral referral = m.referralMapper.newReferral(patient, professional, "normal", "Review", null, skin);
        assertTrue(referral.isValidFor(patient, professional, m.medicalServiceMapper.find("MS2")));
        assertTrue(new SpecialityWaitlistEntry("W", patient, 3, "waiting", null, null, skin).matches(slot));
        Appointment booked = m.appointmentMapper.newAppointment(patient, professional, slot.getSchedule().getClinic(), m.medicalServiceMapper.find("MS2"), slot, referral);
        assertThrows(IllegalArgumentException.class, () -> m.healthcareProfessionalMapper.update(professional.getProfessionalID(), "Alex", "One", "Dr", List.of(heart), ProfessionalType.Specialist));
        Path csv = directory.resolve("availability.csv");
        csv(m).exportToCSV(csv.toString());
        assertTrue(Files.readString(csv).contains("Cardiology; Dermatology"));
        MapperContext copied = new MapperContext(directory.resolve("copy.db"));
        assertEquals(1, csv(copied).importFromCSV(csv.toString()));
        assertEquals(2, copied.healthcareProfessionalMapper.findAll().get(0).getSpecialities().size());
        assertEquals(0, csv(copied).importFromCSV(csv.toString()));
        assertEquals(booked.getAppointmentID(), new MapperContext(directory.resolve("clinic.db")).appointmentMapper.findAll().get(0).getAppointmentID());
    }

    @Test void resourcesShareAvailabilityButNeverAppearAsProfessionalSlotsOrCsvRows() throws Exception {
        MapperContext m = new MapperContext(directory.resolve("clinic.db"));
        var specialty = m.medicalSpecialityMapper.findOrCreate("General");
        var professional = m.healthcareProfessionalMapper.findOrCreate("Alex", "One", "Dr", specialty, ProfessionalType.FamilyPhysician);
        Availability slot = slot(m, professional, 9);
        Resource resource = m.resourceMapper.create("Room", "Room");
        m.resourceMapper.addAvailability(resource, slot.getDate(), LocalTime.of(8, 0), LocalTime.of(12, 0));
        m.resourceMapper.addAvailability(resource, slot.getDate(), LocalTime.of(8, 0), LocalTime.of(12, 0));
        assertEquals(2, m.availabilityMapper.findAll().size());
        assertEquals(1, m.availabilityMapper.findAvailable(null, null, slot.getStart(), slot.getEnd()).size());
        assertThrows(IllegalArgumentException.class, () -> m.resourceMapper.addAvailability(resource, slot.getDate(), LocalTime.of(10, 0), LocalTime.of(13, 0)));
        Path csv = directory.resolve("slots.csv");
        assertEquals(1, csv(m).exportToCSV(csv.toString()));
        m.resourceMapper.requireForService(m.medicalServiceMapper.find("MS1"), resource);
        Appointment booking = m.appointmentMapper.newAppointment(patient(m), professional, slot.getSchedule().getClinic(), m.medicalServiceMapper.find("MS1"), slot, null);
        Availability resourcePeriod = m.availabilityMapper.findAll().stream().filter(a -> a.getResource() != null).findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> m.availabilityMapper.remove(resourcePeriod.getAvailabilityID()));
        m.appointmentMapper.cancelAppointment(booking.getAppointmentID());
        m.availabilityMapper.remove(resourcePeriod.getAvailabilityID());
        assertEquals(1, new MapperContext(directory.resolve("clinic.db")).availabilityMapper.findAll().size());
    }

    @Test void namedStaffAndOptionalWaitlistDatesPersist() {
        Path db = directory.resolve("clinic.db");
        MapperContext m = new MapperContext(db);
        AdministrativeStaff staff = m.administrativeStaffMapper.create("Alex Admin");
        var specialty = m.medicalSpecialityMapper.findOrCreate("General");
        var professional = m.healthcareProfessionalMapper.findOrCreate("Pat", "One", "Dr", specialty, ProfessionalType.FamilyPhysician);
        var patient = patient(m);
        var slot = slot(m, professional, 9);
        m.appointmentMapper.newAppointment(patient, professional, slot.getSchedule().getClinic(), m.medicalServiceMapper.find("MS1"), slot, null);
        var entry = m.waitlistEntryMapper.join(patient, professional, null, null, null, 3, staff);
        assertThrows(IllegalArgumentException.class, () -> m.waitlistEntryMapper.join(patient, professional, null, null, null, 3));
        assertThrows(IllegalArgumentException.class, () -> m.waitlistEntryMapper.join(patient, null, null, null, null, 3));
        assertThrows(IllegalArgumentException.class, () -> m.waitlistEntryMapper.join(patient, professional, null, slot.getDate(), null, 3));
        MapperContext reopened = new MapperContext(db);
        var saved = reopened.waitlistEntryMapper.findWaiting().get(0);
        assertEquals(staff, saved.getStaff());
        assertNull(saved.getDateFrom());
        assertNull(saved.getDateTo());
        AdministrativeStaff second = m.administrativeStaffMapper.create("Other Admin");
        m.waitlistEntryMapper.changePriority(entry.getEntryID(), 1, second);
        assertEquals(second, new MapperContext(db).waitlistEntryMapper.findWaiting().get(0).getStaff());
    }

    @Test void consoleSearchesBeforeJoiningAndAllowsUndatedProfessionalRequests() {
        MapperContext m = new MapperContext(directory.resolve("clinic.db"));
        var specialty = m.medicalSpecialityMapper.findOrCreate("General");
        var professional = m.healthcareProfessionalMapper.findOrCreate("Alex", "One", "Dr", specialty, ProfessionalType.FamilyPhysician);
        var patient = patient(m);
        var slot = slot(m, professional, 9);
        String output = console(m, "11\n1\n1\n1\n\n0\n");
        assertTrue(output.contains("Matching availability found"));
        assertTrue(m.waitlistEntryMapper.findWaiting().isEmpty());
        m.appointmentMapper.newAppointment(patient, professional, slot.getSchedule().getClinic(), m.medicalServiceMapper.find("MS1"), slot, null);
        output = console(m, "11\n1\n1\n1\n\n3\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertEquals(1, m.waitlistEntryMapper.findWaiting().size());
        assertNotNull(m.waitlistEntryMapper.findWaiting().get(0).getStaff());
    }

    @Test void consoleRegistersAndUpdatesMultipleSpecialtiesAndSelectsNamedStaff() {
        MapperContext m = new MapperContext(directory.resolve("clinic.db"));
        String output = console(m, "2\nAlex\nOne\nDr\n2\nCardiology; Dermatology\nMain Clinic\n19\nAlex Admin\n20\n1\n1\n16\n1\nAlex\nOne\nDr\nCardiology; Neurology\n2\n1\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertEquals("Cardiology; Neurology", m.healthcareProfessionalMapper.findAll().get(0).getSpecialityNames());
        assertEquals(2, m.administrativeStaffMapper.findAll().size());
    }

    private static Patient patient(MapperContext m) {
        return new RegisterPatientController(m.patientMapper).registerPatient(Map.of("firstName", "Test", "lastName", "Patient", "dateOfBirth", "2000-01-01", "phoneNumber", "123"), null);
    }
    private static Availability slot(MapperContext m, HealthcareProfessional p, int hour) {
        var clinic = m.clinicLocationMapper.findOrCreate("Main Clinic");
        var schedule = m.professionalScheduleMapper.findOrCreate(p, clinic);
        var slot = new Availability(schedule, LocalDate.of(2030, 1, 15), LocalTime.of(hour, 0), LocalTime.of(hour, 30));
        m.availabilityMapper.addAll(List.of(slot));
        return slot;
    }
    private static AvailabilityCSV csv(MapperContext m) {
        return new AvailabilityCSV(m.availabilityMapper, m.professionalScheduleMapper, m.healthcareProfessionalMapper, m.medicalSpecialityMapper, m.clinicLocationMapper);
    }
    private static String console(MapperContext m, String commands) {
        var bytes = new java.io.ByteArrayOutputStream();
        var prior = System.out;
        try (var stream = new java.io.PrintStream(bytes)) {
            System.setOut(stream);
            new Console(m, new java.util.Scanner(commands)).run();
        } finally { System.setOut(prior); }
        return bytes.toString(java.nio.charset.StandardCharsets.UTF_8);
    }
}
