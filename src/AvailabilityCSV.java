
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Handles CSV import and export of professional availability.
 * Validates imported records, skips duplicate slots and prevents
 * conflicting professional details or overlapping availability.
 */
public class AvailabilityCSV {
    private static final List<String> HEADERS = List.of("First Name", "Last Name", "Title", "Type", "Specialty", "Date", "Start", "End");
    private final AvailabilityMapper availabilityMapper;
    private final ProfessionalScheduleMapper professionalScheduleMapper;
    private final HealthcareProfessionalMapper healthcareProfessionalMapper;
    private final MedicalSpecialityMapper medicalSpecialityMapper;
    private final ClinicLocationMapper clinicLocationMapper;

    /**
     * Initializes CSV handling with the required persistence mappers.
     * @param availabilityMapper mapper for availability slots
     * @param professionalScheduleMapper mapper for professional schedules
     * @param healthcareProfessionalMapper mapper for healthcare professionals
     * @param medicalSpecialityMapper mapper for medical specialties
     * @param clinicLocationMapper mapper for clinic locations
     */
    public AvailabilityCSV(AvailabilityMapper availabilityMapper, ProfessionalScheduleMapper professionalScheduleMapper,
                           HealthcareProfessionalMapper healthcareProfessionalMapper, MedicalSpecialityMapper medicalSpecialityMapper,
                           ClinicLocationMapper clinicLocationMapper) {
        this.availabilityMapper = availabilityMapper;
        this.professionalScheduleMapper = professionalScheduleMapper;
        this.healthcareProfessionalMapper = healthcareProfessionalMapper;
        this.medicalSpecialityMapper = medicalSpecialityMapper;
        this.clinicLocationMapper = clinicLocationMapper;
    }

    /**
     * Imports professional availability from a UTF-8 CSV file.
     * Validates all records before persisting new availability in a transaction.
     * Identical availability slots are skipped.
     *
     * @param filePath path to the CSV input file
     * @return number of newly imported availability slots
     * @throws IOException if the input file cannot be read
     * @throws IllegalArgumentException if headers, records, professional
     *         information or availability intervals are invalid
     */
    public int importFromCSV(String filePath) throws IOException {
        List<List<String>> rows = Csv.read(Files.readString(Path.of(filePath), StandardCharsets.UTF_8));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("CSV is empty. A header row is required.");
        }
        List<String> headers = rows.get(0).stream().map(String::strip).toList();

        // Require all mandatory headers and allow Clinic as the only optional header.
        if (!headers.containsAll(HEADERS) || new HashSet<>(headers).size() != headers.size()
                || headers.stream().anyMatch(header -> !HEADERS.contains(header) && !header.equals("Clinic"))) {
            throw new IllegalArgumentException("CSV headers must be: " + String.join(",", HEADERS) + " (plus optional Clinic).");
        }

        // Include existing availability when checking imported records for conflicts.
        List<CsvSlot> known = new ArrayList<>();
        for (Availability slot : availabilityMapper.findProfessionalSlots()) {
            known.add(CsvSlot.from(slot));
        }

        // Validate the entire file before performing any database writes.
        List<CsvSlot> pending = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            try {
                CsvSlot candidate = parse(headers, rows.get(index));
                validateProfessional(candidate);
                boolean duplicate = false;
                for (CsvSlot existing : known) {
                    if (candidate.sameProfessional(existing)) {
                        if (!candidate.title().equalsIgnoreCase(existing.title())
                            || candidate.type() != existing.type() || !candidate.specialty().equalsIgnoreCase(existing.specialty())) {
                            throw new IllegalArgumentException("Conflicting title/type/specialty for " + candidate.firstName() + " " + candidate.lastName());
                        }

                        // Skip identical slots but reject other overlapping intervals,
                        // including conflicts between different clinic locations.
                        if (candidate.date().equals(existing.date()) && candidate.start().isBefore(existing.end())
                                && existing.start().isBefore(candidate.end())) {
                            if (candidate.start().equals(existing.start()) && candidate.end().equals(existing.end())
                                    && candidate.clinic().equalsIgnoreCase(existing.clinic())) {
                                duplicate = true;
                            } else {
                                throw new IllegalArgumentException("Overlapping availability for " + candidate.firstName() + " " + candidate.lastName());
                            }
                        }
                    }
                }
                if (!duplicate) {
                    // Include accepted records in subsequent checks within the same file.
                    known.add(candidate);
                    pending.add(candidate);
                }
            } catch (IllegalArgumentException | DateTimeParseException exception) {
                throw new IllegalArgumentException("CSV record " + (index + 1) + ": " + exception.getMessage()
                        + " Nothing was imported.");
            }
        }

        // Persist related entities and availability together to prevent partial imports.
        return availabilityMapper.context.transaction(() -> {
            List<Availability> slots = new ArrayList<>();
            for (CsvSlot row : pending) {
                List<MedicalSpeciality> specialties = java.util.Arrays.stream(row.specialty().split(";"))
                        .map(String::strip).map(medicalSpecialityMapper::findOrCreate).toList();
                HealthcareProfessional professional = healthcareProfessionalMapper.findOrCreate(row.firstName(), row.lastName(), row.title(), specialties, row.type());
                ClinicLocation clinic = clinicLocationMapper.findOrCreate(row.clinic());
                ProfessionalSchedule schedule = professionalScheduleMapper.findOrCreate(professional, clinic);
                slots.add(new Availability(schedule, row.date(), row.start(), row.end()));
            }
            availabilityMapper.addAll(slots);
            return slots.size();
        });
    }

    /**
     * Exports stored professional availability to a UTF-8 CSV file.
     * Resource availability and appointment records are not exported.
     * Creates missing parent directories and replaces an existing target file.
     *
     * @param filePath destination CSV file path
     * @return number of exported availability slots
     * @throws IOException if the output file cannot be created or written
     */
    public int exportToCSV(String filePath) throws IOException {
        List<String> headers = new ArrayList<>(HEADERS);
        headers.add("Clinic");
        StringBuilder text = new StringBuilder(Csv.writeRow(headers));
        List<Availability> slots = availabilityMapper.findProfessionalSlots();
        for (Availability slot : slots) {
            CsvSlot row = CsvSlot.from(slot);
            text.append(Csv.writeRow(List.of(row.firstName(), row.lastName(), row.title(), row.type().name(), row.specialty(),
                    row.date().toString(), row.start().toString(), row.end().toString(), row.clinic())));
        }
        Path target = Path.of(filePath).toAbsolutePath();
        Files.createDirectories(target.getParent());

        // Write to a temporary file before replacing the destination to reduce
        // the risk of leaving a partially written CSV file.
        Path temporary = Files.createTempFile(target.getParent(), ".availability-", ".csv");
        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                // Fall back to regular replacement when atomic moves are unsupported.
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return slots.size();
    }

    /**
     * Parses and validates a CSV record using its header names.
     * @param headers CSV column headers
     * @param values values from the current record
     * @return validated CSV availability record
     * @throws IllegalArgumentException if required fields or values are invalid
     * @throws DateTimeParseException if a date or time cannot be parsed
     */
    private CsvSlot parse(List<String> headers, List<String> values) {
        if (values.size() != headers.size()) {
            throw new IllegalArgumentException("Incorrect number of columns.");
        }
        List<String> fields = values.stream().map(String::strip).toList();
        for (String header : HEADERS) {
            Checks.text(fields.get(headers.indexOf(header)), header);
        }
        ProfessionalType type;
        try {
            type = ProfessionalType.valueOf(fields.get(headers.indexOf("Type")));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Type must be one of: " + String.join(", ",
                    java.util.Arrays.stream(ProfessionalType.values()).map(Enum::name).toList()));
        }
        LocalDate date = LocalDate.parse(fields.get(headers.indexOf("Date")));
        LocalTime start = LocalTime.parse(fields.get(headers.indexOf("Start")));
        LocalTime end = LocalTime.parse(fields.get(headers.indexOf("End")));
        Checks.interval(start, end);

        // Maintain compatibility with CSV files that omit the optional Clinic column.
        String clinic = headers.contains("Clinic") ? Checks.text(fields.get(headers.indexOf("Clinic")), "Clinic") : "Main Clinic";

        // Normalize semicolon-separated specialties for consistent comparisons.
        return new CsvSlot(fields.get(headers.indexOf("First Name")), fields.get(headers.indexOf("Last Name")),
                fields.get(headers.indexOf("Title")), type,
                String.join("; ", java.util.Arrays.stream(fields.get(headers.indexOf("Specialty")).split(";", -1))
                        .map(s -> Checks.text(s, "Specialty")).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList()), clinic, date, start, end);
    }

    /**
     * Checks imported professional details against existing persistent records.
     * @param row imported availability record
     * @throws IllegalArgumentException if existing professional details conflict
     */
    private void validateProfessional(CsvSlot row) {
        HealthcareProfessional existing = healthcareProfessionalMapper.findByName(row.firstName(), row.lastName());
        if (existing != null && (!existing.getTitle().equalsIgnoreCase(row.title()) || existing.getType() != row.type()
                || !existing.getSpecialityNames().equalsIgnoreCase(row.specialty()))) {
            throw new IllegalArgumentException("This professional already has different title/type/specialty details.");
        }
    }

    /**
     * Internal representation of a CSV availability record used for
     * validation, duplicate detection and conversion between CSV and domain objects.
     */
    private record CsvSlot(String firstName, String lastName, String title, ProfessionalType type, String specialty, String clinic,
                           LocalDate date, LocalTime start, LocalTime end) {

        /**
         * Converts a professional availability object into a CSV record.
         * @param slot professional availability slot
         * @return corresponding CSV record
         */
        static CsvSlot from(Availability slot) {
            HealthcareProfessional professional = slot.getSchedule().getProfessional();
            return new CsvSlot(professional.getFirstName(), professional.getLastName(), professional.getTitle(), professional.getType(),
                    professional.getSpecialityNames(), slot.getSchedule().getClinic().getAddress(),
                    slot.getDate(), slot.getStartTime(), slot.getEndTime());
        }

        /**
         * Compares professional names without considering capitalization.
         * @param other CSV record to compare
         * @return true if both records have matching professional names
         */
        boolean sameProfessional(CsvSlot other) {
            return firstName.equalsIgnoreCase(other.firstName()) && lastName.equalsIgnoreCase(other.lastName());
        }
    }
}
