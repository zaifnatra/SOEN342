import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Component;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.component.VEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public final class CalendarExportTest {
    @TempDir Path directory;
    private Path file;
    private CalendarExportController controller;
    private AppointmentMapper appointments;
    private Patient patient;
    private HealthcareProfessional professional;
    private ClinicLocation clinic;
    private ProfessionalSchedule schedule;
    private MedicalService generalService;
    private LocalDate today;
    private LocalDate futureDate;

    @BeforeEach
    void setUp() {
        file = directory.resolve("appointments.ics");
        patient = new Patient("P1", "John", "Smith", LocalDate.of(2000, 1, 1), "5145550100",
                new InsuranceInformation("PRIVATE-RAMQ-123", "PRIVATE-INSURANCE"));
        Patient otherPatient = new Patient("P2", "Jane", "Brown", LocalDate.of(2001, 2, 3), "5145550101",
                new InsuranceInformation("PRIVATE-RAMQ-456", "PRIVATE-PLAN"));
        MedicalSpeciality cardiology = new MedicalSpeciality("S1", "Cardiology");
        professional = new HealthcareProfessional("H1", "Alex", "One", "Dr", cardiology,
                ProfessionalType.Specialist);
        HealthcareProfessional otherProfessional = new HealthcareProfessional("H2", "Sam", "Two", "Dr",
                cardiology, ProfessionalType.Specialist);
        clinic = new ClinicLocation("C1", "Test Clinic");
        ClinicLocation otherClinic = new ClinicLocation("C2", "Second Clinic");
        generalService = new MedicalService("M1", "General consultation", false);
        MedicalService specialistService = new MedicalService("M2", "Specialist consultation", true);
        schedule = new ProfessionalSchedule("SC1", professional, clinic);
        ProfessionalSchedule otherSchedule = new ProfessionalSchedule("SC2", otherProfessional, otherClinic);
        ReferralMapper referrals = new InMemoryReferralMapper();
        Referral professionalReferral = referrals.newReferral(patient, otherProfessional, "normal",
                "Confidential clinical reason", professional, null);
        Referral specialityReferral = referrals.newReferral(otherPatient, professional, "normal",
                "Confidential diagnosis", null, cardiology);
        today = LocalDate.now(ZoneId.of("America/Montreal"));
        futureDate = today.plusDays(10);
        appointments = new InMemoryAppointmentMapper();
        appointments.newAppointment(patient, professional, clinic, specialistService,
                slot(schedule, futureDate, 9), professionalReferral);
        appointments.newAppointment(otherPatient, otherProfessional, otherClinic, specialistService,
                slot(otherSchedule, futureDate, 10), specialityReferral);
        appointments.newAppointment(patient, professional, clinic, generalService,
                slot(schedule, today.minusDays(10), 11), null);
        appointments.newAppointment(patient, professional, clinic, generalService,
                slot(schedule, futureDate, 14), null);
        appointments.newAppointment(patient, professional, clinic, generalService,
                slot(schedule, today, 9), null);
        controller = new CalendarExportController(appointments);
    }

    @ParameterizedTest
    @ValueSource(strings = {"patient", "professional", "professional-referral", "speciality-referral"})
    void excludesCancelledAppointmentsInEveryExport(String mode) throws Exception {
        Appointment original = appointments.findAll().get(mode.equals("speciality-referral") ? 1 : 0);
        Appointment replacement = appointments.newAppointment(original.getPatient(), original.getProfessional(),
                original.getClinic(), original.getService(),
                slot(original.getSlot().getSchedule(), futureDate, 16), original.getReferral());
        original.cancel();
        switch (mode) {
            case "patient" -> controller.exportByPatient("P1", futureDate, file);
            case "professional" -> controller.exportByProfessional("H1", futureDate, file);
            case "professional-referral" -> controller.exportByReferralType("professional", futureDate, file);
            case "speciality-referral" -> controller.exportByReferralType("speciality", futureDate, file);
            default -> throw new AssertionError(mode);
        }
        if (mode.equals("patient") || mode.equals("professional")) {
            assertIds("AP4", replacement.getAppointmentID());
        } else {
            assertIds(replacement.getAppointmentID());
        }
    }

    @Test
    void onlyCancelledMatchesDoNotCreateOrOverwriteFile() throws Exception {
        appointments.findAll().get(1).cancel();
        assertThrows(IllegalArgumentException.class, () -> controller.exportByPatient("P2", futureDate, file));
        assertFalse(Files.exists(file));
        Files.writeString(file, "Keep existing file");
        assertThrows(IllegalArgumentException.class, () -> controller.exportByPatient("P2", futureDate, file));
        assertEquals("Keep existing file", Files.readString(file));
    }

    @Test
    void filtersByPatient() throws Exception {
        controller.exportByPatient("P1", futureDate, file);
        assertIds("AP1", "AP4");
    }

    @Test
    void filtersByProfessional() throws Exception {
        controller.exportByProfessional("H2", futureDate, file);
        assertIds("AP2");
    }

    @ParameterizedTest
    @CsvSource({"professional, AP1", "speciality, AP2", "PROFESSIONAL, AP1", "SPECIALITY, AP2"})
    void filtersByReferralType(String type, String expected) throws Exception {
        controller.exportByReferralType(type, futureDate, file);
        assertIds(expected);
    }

    @Test
    void defaultDateIncludesTodayAndFutureButNotPast() throws Exception {
        controller.exportByPatient("P1", null, file);
        assertIds("AP1", "AP4", "AP5");
    }

    @Test
    void customStartDateIsInclusive() throws Exception {
        controller.exportByPatient("P1", today.minusDays(10), file);
        assertIds("AP1", "AP3", "AP4", "AP5");
    }

    @ParameterizedTest
    @ValueSource(strings = {"patient", "professional", "professional-referral", "speciality-referral"})
    void includesProfessionalDetailsWithoutConfidentialFieldsInEveryExport(String mode) throws Exception {
        switch (mode) {
            case "patient" -> controller.exportByPatient("P1", today.minusDays(10), file);
            case "professional" -> controller.exportByProfessional("H1", today.minusDays(10), file);
            case "professional-referral" -> controller.exportByReferralType("professional", null, file);
            case "speciality-referral" -> controller.exportByReferralType("speciality", null, file);
            default -> throw new AssertionError(mode);
        }
        Calendar calendar = readCalendar();
        Set<String> allowed = Set.of("UID", "DTSTAMP", "DTSTART", "DTEND", "SUMMARY", "DESCRIPTION", "LOCATION");
        for (VEvent event : calendar.<VEvent>getComponents(Component.VEVENT)) {
            assertEquals(allowed, event.getProperties().stream().map(Property::getName).collect(Collectors.toSet()));
            assertEquals(allowed.size(), event.getProperties().size(), "No duplicate properties");
            boolean secondProfessional = event.getRequiredProperty(Property.UID).getValue().equals("AP2@soen342");
            String expectedTitle = mode.equals("professional") ? "Appointment"
                    : secondProfessional ? "Appointment with Dr Sam Two" : "Appointment with Dr Alex One";
            assertEquals(expectedTitle,
                    event.getRequiredProperty(Property.SUMMARY).getValue());
            assertEquals("Professional type: Specialist\nSpecialty: Cardiology",
                    event.getRequiredProperty(Property.DESCRIPTION).getValue());
            assertEquals(secondProfessional ? "Second Clinic" : "Test Clinic",
                    event.getRequiredProperty(Property.LOCATION).getValue());
        }
        String content = Files.readString(file);
        for (String secret : List.of("John", "Smith", "Jane", "Brown", "5145550100", "5145550101",
                "PRIVATE-RAMQ-123", "PRIVATE-RAMQ-456", "PRIVATE-INSURANCE", "PRIVATE-PLAN",
                "Confidential clinical reason", "Confidential diagnosis", "20000101", "20010203")) {
            assertFalse(content.contains(secret), "Confidential value leaked: " + secret);
        }
    }

    @Test
    void preservesAccentsPunctuationAndLongTextWithoutInjectingCalendarProperties() throws Exception {
        String firstName = "Élodie, Test;";
        String lastName = "Example\nATTENDEE:must-stay-in-title";
        String specialty = "Médecine familiale; prévention";
        String address = "Clinique Montréal, aile A; " + "Bâtiment ".repeat(12) + "\nÉtage 2";
        HealthcareProfessional doctor = new HealthcareProfessional("H3", firstName, lastName, "Dr",
                new MedicalSpeciality("S3", specialty), ProfessionalType.FamilyPhysician);
        ClinicLocation location = new ClinicLocation("C3", address);
        ProfessionalSchedule doctorSchedule = new ProfessionalSchedule("SC3", doctor, location);
        AppointmentMapper appointments = new InMemoryAppointmentMapper();
        appointments.newAppointment(patient, doctor, location, generalService,
                slot(doctorSchedule, futureDate, 9), null);
        new CalendarExportController(appointments).exportByPatient("P1", futureDate, file);
        List<VEvent> events = readCalendar().getComponents(Component.VEVENT);
        assertEquals(1, events.size());
        assertEquals("Appointment with Dr " + firstName + " " + lastName,
                events.get(0).getRequiredProperty(Property.SUMMARY).getValue());
        assertEquals("Professional type: Family physician\nSpecialty: " + specialty,
                events.get(0).getRequiredProperty(Property.DESCRIPTION).getValue());
        assertEquals(address, events.get(0).getRequiredProperty(Property.LOCATION).getValue());
        assertTrue(events.get(0).getProperty(Property.ATTENDEE).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"2030-01-15, 20300115T140000Z, 20300115T143000Z",
                "2030-07-15, 20300715T130000Z, 20300715T133000Z"})
    void preservesExactTimesInWinterAndSummer(String date, String start, String end) throws Exception {
        AppointmentMapper appointments = new InMemoryAppointmentMapper();
        appointments.newAppointment(patient, professional, clinic, generalService,
                slot(schedule, LocalDate.parse(date), 9), null);
        new CalendarExportController(appointments).exportByPatient("P1", LocalDate.parse(date), file);
        List<VEvent> events = readCalendar().getComponents(Component.VEVENT);
        assertEquals(1, events.size());
        VEvent event = events.get(0);
        assertEquals(start, event.getRequiredProperty(Property.DTSTART).getValue());
        assertEquals(end, event.getRequiredProperty(Property.DTEND).getValue());
        assertTrue(event.getRequiredProperty(Property.DTSTAMP).getValue().endsWith("Z"));
    }

    @Test
    void repeatedExportsPreserveAppointmentUids() throws Exception {
        controller.exportByPatient("P1", futureDate, file);
        Set<String> first = ids(readCalendar());
        controller.exportByProfessional("H1", futureDate, file);
        assertEquals(first, ids(readCalendar()));
    }

    @Test
    void noMatchesDoNotCreateAnInvalidEmptyCalendar() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> controller.exportByPatient("P1", futureDate.plusDays(1), file));
        assertTrue(error.getMessage().contains("No appointments match"));
        assertFalse(Files.exists(file));
    }

    @Test
    void noMatchesDoNotOverwriteExistingFile() throws Exception {
        Files.writeString(file, "existing calendar");
        assertThrows(IllegalArgumentException.class,
                () -> controller.exportByPatient("P1", futureDate.plusDays(1), file));
        assertEquals("existing calendar", Files.readString(file));
    }

    @Test
    void invalidReferralTypeDoesNotOverwriteExistingFile() throws Exception {
        Files.writeString(file, "existing calendar");
        assertThrows(IllegalArgumentException.class,
                () -> controller.exportByReferralType("invalid", futureDate, file));
        assertEquals("existing calendar", Files.readString(file));
    }

    @Test
    void fileWriteFailureIsReported() {
        assertThrows(IOException.class,
                () -> controller.exportByPatient("P1", futureDate, directory));
    }

    private static Availability slot(ProfessionalSchedule schedule, LocalDate date, int hour) {
        return new Availability(schedule, date, LocalTime.of(hour, 0), LocalTime.of(hour, 30));
    }

    private Calendar readCalendar() throws Exception {
        try (var input = Files.newInputStream(file)) {
            Calendar calendar = new CalendarBuilder().build(input);
            assertFalse(calendar.validate().hasErrors(), () -> calendar.validate().toString());
            assertEquals("2.0", calendar.getRequiredProperty(Property.VERSION).getValue());
            assertEquals("-//SOEN342//Appointment System//EN", calendar.getRequiredProperty(Property.PRODID).getValue());
            return calendar;
        }
    }

    private void assertIds(String... expected) throws Exception {
        Calendar calendar = readCalendar();
        Set<String> expectedIds = java.util.Arrays.stream(expected).map(id -> id + "@soen342")
                .collect(Collectors.toSet());
        assertEquals(expectedIds, ids(calendar));
        assertEquals(expected.length, calendar.getComponents().size());
    }

    private static Set<String> ids(Calendar calendar) {
        return calendar.<VEvent>getComponents(Component.VEVENT).stream()
                .map(event -> event.getRequiredProperty(Property.UID).getValue()).collect(Collectors.toSet());
    }
}
