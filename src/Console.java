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

/**
 * Provides the console interface for the clinic appointment tracking system.
 * Displays role-specific menus, validates user input and delegates operations
 * to controllers and persistence mappers.
 * Role selection simulates authorized actors rather than authenticating users.
 */

public class Console {
    private final MapperContext mappers;
    private final Scanner input;
    private final CalendarExportController calendarExportController;
    private final RegisterPatientController registerPatientController;
    private final AvailabilityCSV availabilityCSV;

/** Creates a console using the default mapper context and standard input. */
    public Console() { this(new MapperContext(), new Scanner(System.in)); }

    Console(MapperContext mappers, Scanner input) {
        this.mappers = mappers;
        this.input = input;
        calendarExportController = new CalendarExportController(mappers.appointmentMapper);
        registerPatientController = new RegisterPatientController(mappers.patientMapper);
        availabilityCSV = new AvailabilityCSV(mappers.availabilityMapper, mappers.professionalScheduleMapper,
                mappers.healthcareProfessionalMapper, mappers.medicalSpecialityMapper, mappers.clinicLocationMapper);
    }

    private String role = "Staff";
    private String actorID = "AS-demo";

    private AdministrativeStaff staff() {
        return role.equals("Staff") ? Checks.required(mappers.administrativeStaffMapper.find(actorID), "Staff") : null;
    }

    // Internal action IDs remain stable even when displayed menu numbers vary by role.

    private static final List<String> ACTION_LABELS = List.of(
            "Exit", "Import availability CSV", "Register professional and workplace", "Register patient",
            "Add availability", "Search availability", "Book appointment", "Export availability CSV",
            "Export appointments to calendar", "Create referral", "Record consultation", "Request follow-up",
            "Cancel appointment", "Reschedule appointment", "Join waitlist", "Manage waitlist", "Search patients",
            "View administrative information", "View clinical record", "Register patient arrival",
            "Update professional", "Delete availability", "Switch role", "Manage service resources",
            "Register administrative staff");

    private List<String> menuActions() {
        return switch (role) {
            case "Professional" -> List.of("9", "10", "11", "18", "5", "22");
            case "Patient" -> List.of("6", "12", "13", "14", "17", "5", "22");
            default -> List.of("1", "2", "3", "4", "5", "6", "7", "8", "12", "13", "14", "15", "16", "17", "19", "20", "21", "23", "24", "22");
        };
    }

    private void authorizeOption(String option) {
        if (!option.equals("0") && !menuActions().contains(option))
            throw new IllegalArgumentException("This option is not available for " + role + ".");
    }

// Patients can see their own record and healthcare professionals can see patients that have confirmed appointments assigned to them
    private List<Patient> accessiblePatients() {
        if (role.equals("Patient")) return List.of(Checks.required(mappers.patientMapper.find(actorID), "Patient"));
        if (role.equals("Professional")) return mappers.appointmentMapper.findAll().stream()
                .filter(a -> a.isConfirmed() && a.getProfessional().getProfessionalID().equals(actorID))
                .map(Appointment::getPatient).distinct().toList();
        return mappers.patientMapper.findAll();
    }

// Restricting appointment selction to records associated with the current actor 
    private List<Appointment> accessibleAppointments() {
        return mappers.appointmentMapper.findAll().stream().filter(a -> switch (role) {
            case "Patient" -> a.getPatient().getPatientID().equals(actorID);
            case "Professional" -> a.getProfessional().getProfessionalID().equals(actorID);
            default -> true;
        }).toList();
    }

   /**
     * Starts the clinic console application.
     */
    public static void main(String[] args) {
        new Console().run();
    }
/** runs the role specific menu loop until exit is selected */
    public void run() {
        printHeading("SOEN 342 - Clinic Proof of Concept");
        while (true) {
            printHeading("Main menu");
            System.out.println("Current session: " + role);
            System.out.println("Only options available to your role are shown.");
            List<String> actions = menuActions();
            for (int i = 0; i < actions.size(); i++) {
                String action = actions.get(i);
                String label = role.equals("Patient") && action.equals("17")
                        ? "View my information" : ACTION_LABELS.get(Integer.parseInt(action));
                System.out.println((i + 1) + ". " + label);
            }
            System.out.println("0. Exit");
            try {
                int selection = chooseNumber("Option", 0, actions.size());
                String option = selection == 0 ? "0" : actions.get(selection - 1);
                authorizeOption(option);
                switch (option) {
                    case "1" -> importAvailability();
                    case "2" -> registerProfessional();
                    case "3" -> registerPatient();
                    case "4" -> makeAvailability();
                    case "5" -> searchAvailability();
                    case "6" -> bookAppointment();
                    case "7" -> exportAvailability();
                    case "8" -> exportCalendar();
                    case "9" -> createReferral();
                    case "10" -> recordConsultation();
                    case "11" -> requestFollowUp();
                    case "12" -> cancelAppointment();
                    case "13" -> rescheduleAppointment();
                    case "14" -> joinWaitlist();
                    case "15" -> manageWaitlist();
                    case "16" -> display(mappers.patientMapper.search(ask("Name, birth date, phone or insurance number")));
                    case "17" -> administrativeInformation();
                    case "18" -> viewClinicalRecord();
                    case "19" -> registerArrival();
                    case "20" -> updateProfessional();
                    case "21" -> deleteAvailability();
                    case "22" -> changeSession();
                    case "23" -> manageResources();
                    case "24" -> System.out.println("Registered: " + mappers.administrativeStaffMapper.create(ask("Staff name")));
                    case "0" -> {
                        System.out.println("Goodbye. Application data is saved in data/clinic.db.");
                        return;
                    }
                    default -> throw new IllegalArgumentException("Choose a menu number.");
                }
                mappers.log(actorID, "menu " + option, "console");
            } catch (IllegalArgumentException | IllegalStateException | IOException exception) {
                System.out.println("Error: " + exception.getMessage());
            } catch (NoSuchElementException exception) {
                System.out.println("\nInput closed. Session ended.");
                return;
            }
        }
    }
 /**
     * Books an appointment starting at the requested time using an available slot.
     * @param patientID identifier of the patient
     * @param professionalID identifier of the healthcare professional
     * @param clinicLocationID identifier of the clinic
     * @param serviceType identifier of the medical service
     * @param requestedDateTime requested appointment start time
     * @param referralID referral identifier, or null or blank when not supplied
     * @return the newly booked appointment
     * @throws IllegalArgumentException if access is denied or no matching free slot exists
     */
    public Appointment bookAppointment(String patientID, String professionalID, String clinicLocationID,
                                       String serviceType, LocalDateTime requestedDateTime, String referralID) {
        if (role.equals("Professional") || (role.equals("Patient") && !actorID.equals(patientID)))
            throw new IllegalArgumentException("Access denied for this patient.");
        Patient patient = Checks.required(mappers.patientMapper.find(patientID), "Patient");
        HealthcareProfessional professional = Checks.required(mappers.healthcareProfessionalMapper.find(professionalID), "Professional");
        ClinicLocation clinic = Checks.required(mappers.clinicLocationMapper.find(clinicLocationID), "Clinic");
        MedicalService service = Checks.required(mappers.medicalServiceMapper.find(serviceType), "Service");
        Checks.required(requestedDateTime, "Appointment date/time");
        Availability slot = searchAvailability(professionalID, clinicLocationID, requestedDateTime,
                requestedDateTime.toLocalDate().plusDays(1).atStartOfDay()).stream()
                .filter(available -> available.getStart().equals(requestedDateTime)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No free slot starts at the requested time."));
        Referral referral = referralID == null || referralID.isBlank() ? null
                : Checks.required(mappers.referralMapper.find(referralID), "Referral");
        return mappers.appointmentMapper.newAppointment(patient, professional, clinic, service, slot, referral);
    }

    /**
     * Retrieves available appointment slots matching the supplied filters.
     * @param professionalID professional identifier, or null for all professionals
     * @param clinicLocationID clinic identifier, or null for all clinics
     * @param from beginning of the search interval
     * @param to end of the search interval
     * @return matching available slots
     */
    public List<Availability> searchAvailability(String professionalID, String clinicLocationID,
                                                 LocalDateTime from, LocalDateTime to) {
        return mappers.availabilityMapper.findAvailable(professionalID, clinicLocationID, from, to);
    }

  /**
     * Generates and stores availability slots for a registered workplace schedule.
     * @param professionalID identifier of the healthcare professional
     * @param clinicLocationID identifier of the clinic
     * @param dateFrom first date of the range
     * @param dateTo last date of the range
     * @param repetitionPattern recurrence rule for selecting dates
     * @param startTime start time of each slot
     * @param endTime end time of each slot
     * @return generated availability slots
     * @throws IllegalArgumentException if the operation is not authorized
     */
    public List<Availability> makeAvailability(String professionalID, String clinicLocationID, LocalDate dateFrom,
                                               LocalDate dateTo, String repetitionPattern, LocalTime startTime, LocalTime endTime) {
        authorizeOption("4");
        ProfessionalSchedule schedule = Checks.required(mappers.professionalScheduleMapper.find(professionalID, clinicLocationID),
                "Professional's schedule at this clinic (register the professional at the clinic first)");
        List<Availability> slots = schedule.makeAvailability(dateFrom, dateTo, repetitionPattern, startTime, endTime);
        mappers.availabilityMapper.addAll(slots);
        return slots;
    }

    /**
     * Imports availability from a CSV file, skipping duplicate slots.
     * @param filePath path to the input CSV file
     * @return number of newly imported slots
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if the operation is not authorized
     */

    public int importAvailability(String filePath) throws IOException {
        authorizeOption("1");
        return availabilityCSV.importFromCSV(filePath);
    }


    /**
     * Exports availability information to a CSV file.
     * @param filePath path to the output CSV file
     * @return number of exported slots
     * @throws IOException if the file cannot be written
     * @throws IllegalArgumentException if the operation is not authorized
     */

    public int exportAvailability(String filePath) throws IOException {
        authorizeOption("7");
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
        List<String> names = specialtyNames(ask("Specialties separated by semicolons"));
        String address = Checks.text(ask("Clinic name/address"), "Clinic name/address");
        // group professional, speciality, and workp;ace registration in one transaction
        HealthcareProfessional professional = mappers.transaction(() -> {
            List<MedicalSpeciality> specialties = names.stream().map(mappers.medicalSpecialityMapper::findOrCreate).toList();
            HealthcareProfessional registered = mappers.healthcareProfessionalMapper.findOrCreate(firstName, lastName, title, specialties, type);
            ClinicLocation clinic = mappers.clinicLocationMapper.findOrCreate(address);
            mappers.professionalScheduleMapper.findOrCreate(registered, clinic);
            return registered;
        });
        System.out.println("Registered " + professional + " at " + address);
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
        HealthcareProfessional professional = choose(mappers.healthcareProfessionalMapper.findAll(), "Professional");
        List<ClinicLocation> clinics = mappers.clinicLocationMapper.findAll().stream()
                .filter(clinic -> mappers.professionalScheduleMapper.find(professional.getProfessionalID(), clinic.getLocationID()) != null).toList();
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
        HealthcareProfessional professional = chooseOptional(mappers.healthcareProfessionalMapper.findAll(), "Professional (0 = all)");
        ClinicLocation clinic = chooseOptional(mappers.clinicLocationMapper.findAll(), "Clinic (0 = all)");
        MedicalSpeciality speciality = chooseOptional(mappers.medicalSpecialityMapper.findAll(), "Speciality (0 = all)");
        System.out.println("Enter the first and last search dates separately. Both dates are included; repeat the date for one day only.");
        LocalDate from = askDate("First date to search");
        LocalDate to = askLastDate(from);
        display(searchAvailability(professional == null ? null : professional.getProfessionalID(),
                clinic == null ? null : clinic.getLocationID(), from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream().filter(s -> speciality == null || s.getSchedule().getProfessional().hasSpeciality(speciality)).toList());
    }

    private void bookAppointment() {
        printHeading("Booking an appointment");
        System.out.println("Choose the patient, then an unbooked slot showing the professional, clinic, date and time.");
        Patient patient = choose(accessiblePatients(), "Patient to book for");
        List<Availability> slots = searchAvailability(null, null, LocalDateTime.MIN, LocalDateTime.MAX);
        if (slots.isEmpty()) System.out.println("No appointment slots are available.");
        Availability slot = slots.isEmpty() ? null : chooseOptional(slots, "Appointment slot (0 = no suitable slot)");
        if (slot == null) {
            String next = choose(List.of("Join waitlist", "Return to main menu"), "Next step");
            if (next.equals("Join waitlist")) joinWaitlist(patient);
            return;
        }
        MedicalService service = choose(mappers.medicalServiceMapper.findAll(), "Type of consultation");
        String referralID = null;
        if (service.isReferralRequired()) {
            List<Referral> eligible = mappers.referralMapper.findAll().stream()
                    .filter(referral -> "approved".equals(referral.getStatus()) && referral.isValidFor(patient, slot.getSchedule().getProfessional(), service)).toList();
            if (eligible.isEmpty()) {
                throw new IllegalArgumentException("No matching referral. A healthcare professional can create one using Create referral in their menu.");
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
                    mappers.healthcareProfessionalMapper.findAll(),
                    "Healthcare professional");

            selectedID = professional.getProfessionalID();
        }

        case 2 -> {
            Patient patient = choose(
                    mappers.patientMapper.findAll(), "Patient");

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


    private void manageResources() {
        String action = choose(List.of("Register resource", "Add resource availability", "Require resource for service"), "Action");
        if (action.equals("Register resource")) {
            System.out.println("Registered: " + mappers.resourceMapper.create(ask("Resource name"), ask("Resource type")));
        } else {
            Resource resource = choose(mappers.resourceMapper.findAll(), "Resource");
            if (action.equals("Add resource availability"))
                mappers.resourceMapper.addAvailability(resource, askDate("Date"), askTime("Start"), askTime("End"));
            else mappers.resourceMapper.requireForService(choose(mappers.medicalServiceMapper.findAll(), "Service"), resource);
            System.out.println("Resource updated.");
        }
    }
// selection changed the session identity witout authenticating credentials 
    private void changeSession() {
        System.out.println("Select the already-authorized actor for this demo. This is not a login screen.");
        String selected = choose(List.of("Staff", "Professional", "Patient"), "Role");
        String id = switch (selected) {
            case "Professional" -> choose(mappers.healthcareProfessionalMapper.findAll(), "Professional").getProfessionalID();
            case "Patient" -> choose(mappers.patientMapper.findAll(), "Patient").getPatientID();
            default -> choose(mappers.administrativeStaffMapper.findAll(), "Staff member").staffID();
        };
        role = selected;
        actorID = id;
    }

    private void createReferral() {
        Patient patient = choose(mappers.patientMapper.findAll(), "Patient");
        String target = choose(List.of("Professional", "Speciality"), "Referral target");
        HealthcareProfessional professional = target.equals("Professional")
                ? choose(mappers.healthcareProfessionalMapper.findAll(), "Target professional") : null;
        MedicalSpeciality speciality = target.equals("Speciality")
                ? choose(mappers.medicalSpecialityMapper.findAll(), "Target speciality") : null;
        Referral referral = mappers.referralMapper.newReferral(patient, mappers.healthcareProfessionalMapper.find(actorID),
                choose(List.of("normal", "urgent"), "Priority"), ask("Clinical reason"), professional, speciality);
        System.out.println("Referral approved: " + referral);
        mappers.log(actorID, "create referral", referral.getReferralID());
    }

    private void recordConsultation() {
        Appointment a = choose(accessibleAppointments().stream().filter(Appointment::isConfirmed).toList(), "Appointment");
        ClinicalRecord record = Checks.required(mappers.clinicalRecordMapper.findForPatient(a.getPatient().getPatientID()), "Clinical record");
        Consultation c = mappers.consultationMapper.newConsultation(a, record,
                ask("Observations"), ask("Diagnoses (optional)"), ask("Treatment recommendations (optional)"),
                ask("Follow-up requirements (optional)"), ask("Additional information (optional)"));
        System.out.println("Consultation recorded: " + c.consultationID());
    }

    private void requestFollowUp() {
        Consultation c = choose(mappers.consultationMapper.findByProfessional(actorID), "Consultation");
        mappers.consultationMapper.requestFollowUp(c.consultationID(), actorID, ask("Follow-up requirements"));
        System.out.println("Follow-up requested. Use Book appointment to schedule it.");
    }

    private void cancelAppointment() {
        Appointment a = choose(accessibleAppointments().stream().filter(Appointment::isConfirmed).toList(), "Appointment");
        List<WaitlistEntry> eligible = mappers.appointmentMapper.cancelAppointment(a.getAppointmentID());
        mappers.log(actorID, "cancel appointment", a.getAppointmentID());
        System.out.println("Appointment cancelled. Eligible waitlisted patients: " + eligible.size());
        if (role.equals("Staff")) {
            display(eligible);
            System.out.println("Contact the listed patients in order, then use Book appointment after acceptance.");
        }
    }

    private void rescheduleAppointment() {
        Appointment a = choose(accessibleAppointments().stream().filter(Appointment::isConfirmed).toList(), "Appointment");
        Availability slot = choose(searchAvailability(a.getProfessional().getProfessionalID(), a.getClinic().getLocationID(),
                LocalDateTime.MIN, LocalDateTime.MAX), "New slot");
        System.out.println("Rescheduled: " + mappers.appointmentMapper.reschedule(a.getAppointmentID(), slot));
        mappers.log(actorID, "reschedule appointment", a.getAppointmentID());
    }

    private void joinWaitlist() {
        joinWaitlist(choose(accessiblePatients(), "Patient"));
    }

    private void joinWaitlist(Patient patient) {
        String target = choose(List.of("Professional", "Speciality", "Date range"), "Waitlist target");
        HealthcareProfessional professional = target.equals("Professional") ? choose(mappers.healthcareProfessionalMapper.findAll(), "Professional") : null;
        MedicalSpeciality speciality = target.equals("Speciality") ? choose(mappers.medicalSpecialityMapper.findAll(), "Speciality") : null;
        LocalDate from = target.equals("Date range") ? askDate("First date") : askOptionalDate("First date (Enter = any date)");
        LocalDate to = from == null ? null : askLastDate(from);
        List<Availability> available = mappers.waitlistEntryMapper.availableFor(patient, professional, speciality, from, to);
        if (!available.isEmpty()) {
            System.out.println("Matching availability found. Use Book appointment instead of joining the waitlist.");
            display(available);
            return;
        }
        // Only staff can assign a priority other than the default normal priority.
        int priority = role.equals("Staff") ? chooseNumber("Priority (1 urgent, 3 normal)", 1, 3) : 3;
        System.out.println("Added to waitlist: " + mappers.waitlistEntryMapper.join(patient, professional, speciality, from, to, priority, staff()));
    }

    private void manageWaitlist() {
        List<WaitlistEntry> waiting = mappers.waitlistEntryMapper.findWaiting();
        if (waiting.isEmpty()) {
            System.out.println("No patients are currently on the waitlist.");
            return;
        }
        WaitlistEntry entry = choose(waiting, "Waitlist entry");
        String action = choose(List.of("Remove", "Change priority"), "Action");
        if (action.equals("Remove")) mappers.waitlistEntryMapper.remove(entry.getEntryID(), staff());
        else mappers.waitlistEntryMapper.changePriority(entry.getEntryID(), chooseNumber("Priority (1 urgent, 3 normal)", 1, 3), staff());
        System.out.println("Waitlist updated.");
    }

    private void administrativeInformation() {
        Patient patient = choose(accessiblePatients(), "Patient");
        System.out.println(patient + " | Date of birth: " + patient.getDateOfBirth());
        InsuranceInformation insurance = patient.getInsuranceInformation();
        if (insurance != null) System.out.println(insurance.getInsuranceType() + " | " + insurance.getInsuranceNumber());
        for (Appointment a : accessibleAppointments()) {
            if (a.getPatient().equals(patient)) System.out.println(a + " | Arrived: " + mappers.appointmentMapper.hasArrived(a.getAppointmentID()));
        }
    }

    private void viewClinicalRecord() {
        Patient patient = choose(accessiblePatients(), "Patient");
        display(mappers.consultationMapper.clinicalRecord(patient.getPatientID(), actorID));
    }

    private void registerArrival() {
        Appointment a = choose(accessibleAppointments().stream().filter(Appointment::isConfirmed).toList(), "Appointment");
        mappers.appointmentMapper.registerArrival(a.getAppointmentID());
        System.out.println("Arrival recorded.");
    }

    private void updateProfessional() {
        HealthcareProfessional professional = choose(mappers.healthcareProfessionalMapper.findAll(), "Professional");
        String first = Checks.text(ask("First name"), "First name");
        String last = Checks.text(ask("Last name"), "Last name");
        String title = Checks.text(ask("Title"), "Title");
        List<String> names = specialtyNames(ask("Specialties separated by semicolons"));
        ProfessionalType type = choose(List.of(ProfessionalType.values()), "Type");
        ClinicLocation clinic = choose(mappers.clinicLocationMapper.findAll(), "Workplace to add or keep");
        mappers.transaction(() -> {
            List<MedicalSpeciality> specialties = names.stream().map(mappers.medicalSpecialityMapper::findOrCreate).toList();
            HealthcareProfessional updated = mappers.healthcareProfessionalMapper.update(professional.getProfessionalID(), first, last, title, specialties, type);
            mappers.professionalScheduleMapper.findOrCreate(updated, clinic);
            return null;
        });
        System.out.println("Professional updated.");
    }

    private void deleteAvailability() {
        Availability slot = choose(mappers.availabilityMapper.findAll(), "Availability to delete");
        mappers.availabilityMapper.remove(slot.getAvailabilityID());
        System.out.println("Availability deleted.");
    }

    private List<String> specialtyNames(String text) {
        return java.util.Arrays.stream(text.split(";", -1)).map(s -> Checks.text(s, "Specialty"))
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private LocalDate askOptionalDate(String prompt) {
        while (true) {
            String answer = ask(prompt + " (YYYY-MM-DD)");
            if (answer.isBlank()) return null;
            try { return LocalDate.parse(answer); }
            catch (DateTimeParseException e) { System.out.println("Enter a valid date or leave it blank."); }
        }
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
