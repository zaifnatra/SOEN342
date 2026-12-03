import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Console {
    private final MapperContext mappers = new MapperContext();
    private final PatientMapper patientMapper = mappers.patientMapper;
    private final HealthcareProfessionalMapper healthcareProfessionalMapper = mappers.healthcareProfessionalMapper;
    private final MedicalSpecialityMapper medicalSpecialityMapper = mappers.medicalSpecialityMapper;
    private final ClinicLocationMapper clinicLocationMapper = mappers.clinicLocationMapper;
    private final ProfessionalScheduleMapper professionalScheduleMapper = mappers.professionalScheduleMapper;
    private final MedicalServiceMapper medicalServiceMapper = mappers.medicalServiceMapper;
    private final ReferralMapper referralMapper = mappers.referralMapper;
    private final AppointmentMapper appointmentMapper = mappers.appointmentMapper;
    private final CalendarExportController calendarExportController =
        new CalendarExportController(appointmentMapper);
    private final AvailabilityMapper availabilityMapper = mappers.availabilityMapper;
    private final RegisterPatientController registerPatientController = new RegisterPatientController(patientMapper);
    private final AvailabilityCSV availabilityCSV = new AvailabilityCSV(availabilityMapper, professionalScheduleMapper,
            healthcareProfessionalMapper, medicalSpecialityMapper, clinicLocationMapper);
    private final Scanner input = new Scanner(System.in);

    public static void main(String[] args) {
        new Console().run();
    }

    public void run() {
        printHeading("SOEN 342 - Clinic Proof of Concept");
        while (true) {
            printHeading("Main menu");
            if (patientMapper.findAll().isEmpty()) {
                System.out.println("""
                        To test the functionality of the code, first register a patient (option 3).
                        Then continue with the rest of the options.
                        """);
            }
            System.out.println("""
                    1. Import from CSV
                    2. Register a healthcare professional and their clinic workplace
                    3. Register a patient who needs an appointment

                    4. Making Availability
                    5. Searching for Availability
                    6. Booking an appointment

                    7. Export to CSV
                    8. Export booked appointments to iCalendar (.ics)

                    0. Exit
                    """);
            try {
                switch (ask("Option")) {
                    case "1" -> importAvailability();
                    case "2" -> registerProfessional();
                    case "3" -> registerPatient();
                    case "4" -> makeAvailability();
                    case "5" -> searchAvailability();
                    case "6" -> bookAppointment();
                    case "7" -> exportAvailability();
                    case "8" -> exportCalendar(); 
                    case "0" -> {
                        System.out.println("Goodbye. Application data is saved in data/clinic.db.");
                        return;
                    }
                    default -> System.out.println("Choose a menu number from 0 to 8.");
                }
            } catch (IllegalArgumentException | IOException exception) {
                System.out.println("Error: " + exception.getMessage());
            } catch (NoSuchElementException exception) {
                System.out.println("\nInput closed. Session ended.");
                return;
            }
        }
    }

    public Appointment bookAppointment(String patientID, String professionalID, String clinicLocationID,
                                       String serviceType, LocalDateTime requestedDateTime, String referralID) {
        Patient patient = Checks.required(patientMapper.find(patientID), "Patient");
        HealthcareProfessional professional = Checks.required(healthcareProfessionalMapper.find(professionalID), "Professional");
        ClinicLocation clinic = Checks.required(clinicLocationMapper.find(clinicLocationID), "Clinic");
        MedicalService service = Checks.required(medicalServiceMapper.find(serviceType), "Service");
        Checks.required(requestedDateTime, "Appointment date/time");
        Availability slot = searchAvailability(professionalID, clinicLocationID, requestedDateTime,
                requestedDateTime.toLocalDate().plusDays(1).atStartOfDay()).stream()
                .filter(available -> available.getStart().equals(requestedDateTime)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No free slot starts at the requested time."));
        Referral referral = referralID == null || referralID.isBlank() ? null
                : Checks.required(referralMapper.find(referralID), "Referral");
        return appointmentMapper.newAppointment(patient, professional, clinic, service, slot, referral);
    }

    public List<Availability> searchAvailability(String professionalID, String clinicLocationID,
                                                 LocalDateTime from, LocalDateTime to) {
        return availabilityMapper.findAvailable(professionalID, clinicLocationID, from, to);
    }

    public List<Availability> makeAvailability(String professionalID, String clinicLocationID, LocalDate dateFrom,
                                               LocalDate dateTo, String repetitionPattern, LocalTime startTime, LocalTime endTime) {
        ProfessionalSchedule schedule = Checks.required(professionalScheduleMapper.find(professionalID, clinicLocationID),
                "Professional's schedule at this clinic (register the professional at the clinic first)");
        List<Availability> slots = schedule.makeAvailability(dateFrom, dateTo, repetitionPattern, startTime, endTime);
        availabilityMapper.addAll(slots);
        return slots;
    }

    public int importAvailability(String filePath) throws IOException {
        return availabilityCSV.importFromCSV(filePath);
    }

    public int exportAvailability(String filePath) throws IOException {
        return availabilityCSV.exportToCSV(filePath);
    }

    private void importAvailability() throws IOException {
        printHeading("Import from CSV");
        String filename = ask("CSV filename in data/ (Enter = availability.csv)");
        if (filename.isBlank()) {
            filename = "availability.csv";
        }
        if (filename.contains("/") || filename.contains("\\") || filename.equals(".") || filename.equals("..")) {
            throw new IllegalArgumentException("Enter only the filename, without a folder path.");
        }
        Path path = Path.of("data").resolve(filename);
        System.out.println("Imported " + importAvailability(path.toString()) + " new slots (duplicates skipped).");
    }

    private void registerProfessional() {
        printHeading("Register a healthcare professional and workplace");
        String firstName = Checks.text(ask("First name"), "First name");
        String lastName = Checks.text(ask("Last name"), "Last name");
        String title = Checks.text(ask("Title, e.g. Dr. or Nurse Practitioner"), "Title");
        ProfessionalType type = choose(List.of(ProfessionalType.values()), "Professional type");
        String specialty = Checks.text(ask("Specialty"), "Specialty");
        String address = Checks.text(ask("Clinic name/address"), "Clinic name/address");
        HealthcareProfessional existing = healthcareProfessionalMapper.findByName(firstName, lastName);
        if (existing != null && (!existing.getTitle().equalsIgnoreCase(title)
                || existing.getType() != type || !existing.getSpeciality().getSpecialtyName().equalsIgnoreCase(specialty))) {
            throw new IllegalArgumentException("This professional already has different title/type/specialty details.");
        }
        HealthcareProfessional professional = healthcareProfessionalMapper.findOrCreate(firstName, lastName, title,
                medicalSpecialityMapper.findOrCreate(specialty), type);
        ClinicLocation clinic = clinicLocationMapper.findOrCreate(address);
        professionalScheduleMapper.findOrCreate(professional, clinic);
        System.out.println("Registered " + professional + " at " + clinic);
    }

    private void registerPatient() {
        printHeading("Register a patient");
        Map<String, String> personal = Map.of("firstName", ask("First name"), "lastName", ask("Last name"),
                "dateOfBirth", askDate("Date of birth").toString(), "phoneNumber", askPhoneNumber());
        String insuranceNumber = ask("RAMQ/private insurance number (Enter if none)");
        Map<String, String> insurance = insuranceNumber.isBlank() ? null
                : Map.of("insuranceNumber", insuranceNumber, "insuranceType", ask("Insurance type (RAMQ or insurer name)"));
        System.out.println("Registered " + registerPatientController.registerPatient(personal, insurance));
    }

    private void makeAvailability() {
        printHeading("Making Availability");
        System.out.println("Create appointment slots for a healthcare professional (not a patient booking).");
        System.out.println("Whose availability do you want to add?");
        HealthcareProfessional professional = choose(healthcareProfessionalMapper.findAll(), "Professional");
        List<ClinicLocation> clinics = clinicLocationMapper.findAll().stream()
                .filter(clinic -> professionalScheduleMapper.find(professional.getProfessionalID(), clinic.getLocationID()) != null).toList();
        System.out.println("Where will " + professional.getTitle() + " " + professional.getName() + " see patients?");
        System.out.println("Only clinics registered for this professional are listed. Use option 2 to add another workplace.");
        ClinicLocation clinic = choose(clinics, "Clinic location");
        System.out.println("Enter the first and last dates separately, one date per answer. Both dates are included.");
        System.out.println("For one day only, enter the same date twice. The repeat setting chooses days within this range.");
        LocalDate from = askDate("First date to create slots");
        LocalDate to = askLastDate(from);
        String pattern = ask("Repeat: DAILY, MONTHLY, or weekdays e.g. MONDAY,WEDNESDAY");
        LocalTime start = askTime("Slot start time on each matching day");
        LocalTime end = askTime("Slot end time on each matching day");
        List<Availability> slots = makeAvailability(professional.getProfessionalID(), clinic.getLocationID(), from, to, pattern, start, end);
        System.out.println("Created " + slots.size() + " slots. Each interval is booked as one appointment.");
        display(slots);
    }

    private void searchAvailability() {
        printHeading("Searching for Availability");
        HealthcareProfessional professional = chooseOptional(healthcareProfessionalMapper.findAll(), "Professional (0 = all)");
        ClinicLocation clinic = chooseOptional(clinicLocationMapper.findAll(), "Clinic (0 = all)");
        System.out.println("Enter the first and last search dates separately. Both dates are included; repeat the date for one day only.");
        LocalDate from = askDate("First date to search");
        LocalDate to = askLastDate(from);
        display(searchAvailability(professional == null ? null : professional.getProfessionalID(),
                clinic == null ? null : clinic.getLocationID(), from.atStartOfDay(), to.plusDays(1).atStartOfDay()));
    }

    private void bookAppointment() {
        printHeading("Booking an appointment");
        System.out.println("Choose the patient, then an unbooked slot showing the professional, clinic, date and time.");
        Patient patient = choose(patientMapper.findAll(), "Patient to book for");
        Availability slot = choose(searchAvailability(null, null, LocalDateTime.MIN, LocalDateTime.MAX), "Appointment slot");
        MedicalService service = choose(medicalServiceMapper.findAll(), "Type of consultation");
        String referralID = null;
        if (service.isReferralRequired()) {
            List<Referral> eligible = referralMapper.findAll().stream()
                    .filter(referral -> referral.isValidFor(patient, slot.getSchedule().getProfessional(), service)).toList();
            if (eligible.isEmpty()) {
                throw new IllegalArgumentException("This consultation requires a referral. Referral creation is not available "
                        + "in this PoC; choose General consultation to test booking.");
            }
            referralID = choose(eligible, "Referral").getReferralID();
        }
        Appointment appointment = bookAppointment(patient.getPatientID(), slot.getSchedule().getProfessional().getProfessionalID(),
                slot.getSchedule().getClinic().getLocationID(), service.getServiceID(), slot.getStart(), referralID);
        System.out.println("Appointment confirmed: " + appointment);
    }

    private void exportAvailability() throws IOException {
        
        printHeading("Export to CSV");
        String path = Checks.text(ask("Output CSV path, e.g. exports/availability.csv"), "Output path");
        if (Files.exists(Path.of(path)) && !ask("File exists. Overwrite? (yes/no)").equalsIgnoreCase("yes")) {
            System.out.println("Export cancelled.");
            return;
        }
        System.out.println("Exported " + exportAvailability(path) + " slots to " + Path.of(path).toAbsolutePath());
        System.out.println("Availability only; patient records, referrals and bookings are not exported.");
    }


private void exportCalendar() throws IOException {
    printHeading("Export booked appointments to iCalendar");

    System.out.println("""
            1. Export by healthcare professional
            2. Export by patient
            3. Export by referral type
            """);

    int option = chooseNumber("Export type", 1, 3);

    String selectedID = null;
    String referralType = null;

    switch (option) {
        case 1 -> {
            HealthcareProfessional professional = choose(
                    healthcareProfessionalMapper.findAll(),
                    "Healthcare professional");

            selectedID = professional.getProfessionalID();
        }

        case 2 -> {
            Patient patient = choose(
                    patientMapper.findAll(), "Patient");

            selectedID = patient.getPatientID();
        }

        case 3 -> {
            referralType = choose(
                    List.of("professional", "speciality"),
                    "Referral type");
        }
    }

    String dateInput = ask(
            "Start date (YYYY-MM-DD, Enter = today)");

    LocalDate startDate = null;

    if (!dateInput.isBlank()) {
        try {
            startDate = LocalDate.parse(dateInput);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter a valid start date in YYYY-MM-DD format.");
        }
    }

    String filename = ask(
            "Output filename (Enter = appointments.ics)");

    if (filename.isBlank()) {
        filename = "appointments.ics";
    }

    if (!filename.toLowerCase(java.util.Locale.ROOT).endsWith(".ics")) {
        filename += ".ics";
    }

    Path filePath = Path.of(filename);

    if (Files.exists(filePath)
            && !ask("File exists. Overwrite? (yes/no)")
                    .equalsIgnoreCase("yes")) {
        System.out.println("Export cancelled.");
        return;
    }

    switch (option) {
        case 1 -> calendarExportController.exportByProfessional(
                selectedID, startDate, filePath);

        case 2 -> calendarExportController.exportByPatient(
                selectedID, startDate, filePath);

        case 3 -> calendarExportController.exportByReferralType(
                referralType, startDate, filePath);
    }

    System.out.println("Calendar exported successfully to "
            + filePath.toAbsolutePath());
}


    private void printHeading(String title) {
        System.out.println("\n------------------------------------------------------------");
        System.out.println(title);
        System.out.println("------------------------------------------------------------\n");
    }

    private String ask(String prompt) {
        System.out.println();
        System.out.print(prompt + ": ");
        return input.nextLine().strip();
    }

    private String askPhoneNumber() {
        while (true) {
            try {
                return Checks.phoneNumber(ask("Telephone (required, digits only, e.g. 4381234567)"));
            } catch (IllegalArgumentException exception) {
                System.out.println("Error: " + exception.getMessage());
            }
        }
    }

    private LocalDate askDate(String prompt) {
        while (true) {
            String answer = ask(prompt + " (one date, YYYY-MM-DD, e.g. 2026-11-06)");
            try {
                return LocalDate.parse(answer);
            } catch (DateTimeParseException exception) {
                System.out.println("Enter one valid calendar date, e.g. 2026-11-06. Do not enter a list or a date range.");
            }
        }
    }

    private LocalDate askLastDate(LocalDate firstDate) {
        while (true) {
            LocalDate lastDate = askDate("Last date (on or after " + firstDate + ")");
            if (!lastDate.isBefore(firstDate)) {
                return lastDate;
            }
            System.out.println("The last date cannot be before " + firstDate + ". Enter it again.");
        }
    }

    private LocalTime askTime(String prompt) {
        while (true) {
            String answer = ask(prompt + " (24-hour HH:MM, e.g. 09:00)");
            try {
                return LocalTime.parse(answer);
            } catch (DateTimeParseException exception) {
                System.out.println("Enter one valid time in 24-hour format, e.g. 09:00 or 14:30.");
            }
        }
    }

    private <T> T choose(List<T> values, String prompt) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("No entries for " + prompt + ". Import or register the required data first.");
        }
        System.out.println("\n" + prompt + " — choose a list number:\n");
        display(values);
        int selected = chooseNumber(prompt, 1, values.size());
        return values.get(selected - 1);
    }

    private <T> T chooseOptional(List<T> values, String prompt) {
        System.out.println("\n" + prompt + " — choose a list number:\n");
        display(values);
        int selected = chooseNumber(prompt, 0, values.size());
        return selected == 0 ? null : values.get(selected - 1);
    }

    private int chooseNumber(String prompt, int minimum, int maximum) {
        while (true) {
            String answer = ask(prompt + " (list number " + minimum + "–" + maximum + ")");
            try {
                int selected = Integer.parseInt(answer);
                if (selected >= minimum && selected <= maximum) {
                    return selected;
                }
            } catch (NumberFormatException exception) {
                System.out.println("Enter a list number, not a name or an internal ID.");
                continue;
            }
            System.out.println(minimum == maximum ? "Only option " + minimum + " is listed. Enter " + minimum + "."
                    : "Enter a list number from " + minimum + " to " + maximum + ".");
        }
    }

    private void display(List<?> values) {
        if (values.isEmpty()) {
            System.out.println("No entries found.");
        }
        for (int index = 0; index < values.size(); index++) {
            System.out.println((index + 1) + ". " + values.get(index));
        }
    }
}
