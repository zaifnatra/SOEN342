
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Predicate;

/**
 * Selects confirmed appointments for iCalendar export and delegates file
 * generation to the calendar gateway, keeping filtering separate from formatting.
 */
public final class CalendarExportController {

    private final AppointmentMapper appointmentMapper;
    private final CalendarExportGateway gateway;

    /**
     * Creates a controller backed by the appointment mapper.
     *
     * @param appointmentMapper mapper used to retrieve stored appointments
     */

    public CalendarExportController(AppointmentMapper appointmentMapper) {
        this.appointmentMapper = appointmentMapper;
        this.gateway = new CalendarExportGateway();
    }

    /**
     * Exports confirmed appointments for a selected healthcare professional.
     *
     * @param professionalID identifier of the selected healthcare professional
     * @param startDate inclusive first date, or null to use today's date in Montreal
     * @param filePath destination iCalendar file
     * @throws IllegalArgumentException if no appointments match
     * @throws IOException if calendar validation or writing fails
     */
    public void exportByProfessional(String professionalID,
                                     LocalDate startDate,
                                     Path filePath) throws IOException {

        List<Appointment> appointments = filterAppointments(
                startDate,
                appointment -> appointment.getProfessional()
                        .getProfessionalID().equals(professionalID)
        );
        // the professional is already the export target
        gateway.export(appointments, filePath, false);
    }

    /**
     * Exports confirmed appointments for a selected patient without including patient identity in the calendar.
     *
     * @param patientID identifier of the selected patient
     * @param startDate inclusive first date, or null to use today's date in Montreal
     * @param filePath destination iCalendar file
     * @throws IllegalArgumentException if no appointments match
     * @throws IOException if calendar validation or writing fails
     */
    public void exportByPatient(String patientID,
                                LocalDate startDate,
                                Path filePath) throws IOException {

        List<Appointment> appointments = filterAppointments(
                startDate,
                appointment -> appointment.getPatient()
                        .getPatientID().equals(patientID)
        );

        gateway.export(appointments, filePath, true);
    }

    /**
     * Exports confirmed appointments associated with the selected referral type.
     *
     * @param referralType either professional or speciality (case-insensitive)
     * @param startDate inclusive first date, or null to use today's date in Montreal
     * @param filePath destination iCalendar file
     * @throws IllegalArgumentException if no appointments match or the referral type is invalid
     * @throws IOException if calendar validation or writing fails
     */
    public void exportByReferralType(String referralType,
                                     LocalDate startDate,
                                     Path filePath) throws IOException {

        if (!"professional".equalsIgnoreCase(referralType)
                && !"speciality".equalsIgnoreCase(referralType)) {
            throw new IllegalArgumentException("Invalid referral type.");
        }

        List<Appointment> appointments = filterAppointments(
                startDate,
                appointment -> {
                    if ("professional".equalsIgnoreCase(referralType)) {
                        return appointment.getReferral()
                                instanceof ProfessionalReferral;
                    }

                    return appointment.getReferral()
                            instanceof SpecialityReferral;
                }
        );

        gateway.export(appointments, filePath, true);
    }

    // Apply common filtering rules to all export types.
    private List<Appointment> filterAppointments(
            LocalDate startDate,
            Predicate<Appointment> filter) {
                
        // use the clinic time zone so the default date matches local appointment dates
        LocalDate effectiveStartDate = startDate == null
                ? LocalDate.now(ZoneId.of("America/Montreal"))
                : startDate;

        return appointmentMapper.findAll().stream()
                .filter(Appointment::isConfirmed)
                .filter(appointment ->
                        !appointment.getSlot().getDate()
                                .isBefore(effectiveStartDate))
                .filter(filter)
                .toList();
    }
}
