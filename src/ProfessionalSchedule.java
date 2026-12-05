
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Represents a healthcare professional's schedule at a specific clinic.
 * Supports availability management and recurring availability generation.
 */
public final class ProfessionalSchedule {
    // Identity and workplace links are read-only because availability refers to this schedule.
    private final String scheduleID;
    private final HealthcareProfessional professional;
    private final ClinicLocation clinic;
    private final List<Availability> availabilities = new ArrayList<>();

    /**
     * Creates a schedule associated with a professional and clinic.
     * @param scheduleID unique schedule identifier
     * @param professional associated healthcare professional
     * @param clinic associated clinic location
     * @throws IllegalArgumentException if required information is invalid
     */
    public ProfessionalSchedule(String scheduleID, HealthcareProfessional professional, ClinicLocation clinic) {
        this.scheduleID = Checks.text(scheduleID, "Schedule ID");
        this.professional = Checks.required(professional, "Professional");
        this.clinic = Checks.required(clinic, "Clinic");
    }

    /** @return unique schedule identifier */
    public String getScheduleID() {
        return scheduleID;
    }

    /** @return healthcare professional associated with the schedule */
    public HealthcareProfessional getProfessional() {
        return professional;
    }

    /** @return clinic associated with the schedule */
    public ClinicLocation getClinic() {
        return clinic;
    }

    /**
     * Retrieves the availability currently associated with this schedule.
     * @return unmodifiable copy of the availability list
     */
    public List<Availability> getAvailabilities() {
        return List.copyOf(availabilities);
    }

    // Called by AvailabilityMapper only after the batch has passed overlap validation.
    /**
     * Associates an availability slot with the schedule if its identifier is new.
     * @param availability availability slot to associate
     */
    void addAvailability(Availability availability) {
        Checks.required(availability, "Availability");
        if (availabilities.stream().noneMatch(a -> a.getAvailabilityID().equals(availability.getAvailabilityID())))
            availabilities.add(availability);
    }

    /**
     * Removes an availability association using its identifier.
     * @param slot availability slot to remove
     */
    void removeAvailability(Availability slot) {
        availabilities.removeIf(a -> a.getAvailabilityID().equals(slot.getAvailabilityID()));
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares schedules using their persistent identifiers.
     * @param other object to compare
     * @return true if both objects represent the same schedule
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ProfessionalSchedule that && scheduleID.equals(that.scheduleID);
    }

    /** @return hash code based on the schedule identifier */
    @Override
    public int hashCode() {
        return scheduleID.hashCode();
    }

    /** @return schedule identifier, professional and clinic for display */
    @Override
    public String toString() {
        return "ProfessionalSchedule[scheduleID=" + scheduleID + ", professional=" + professional + ", clinic=" + clinic + "]";
    }

    /**
     * Generates availability slots within an inclusive date range.
     * Supports daily, monthly and selected weekday repetition patterns.
     * Generated slots are returned without directly persisting them.
     *
     * @param dateFrom first date in the requested range
     * @param dateTo last date in the requested range
     * @param repetitionPattern DAILY, MONTHLY or comma-separated weekdays
     * @param startTime start time of each availability interval
     * @param endTime end time of each availability interval
     * @return generated availability slots
     * @throws IllegalArgumentException if the date range, time interval or
     *         repetition pattern is invalid, or no dates match
     */
    public List<Availability> makeAvailability(LocalDate dateFrom, LocalDate dateTo, String repetitionPattern,
                                              LocalTime startTime, LocalTime endTime) {
        Checks.dateRange(dateFrom, dateTo);
        Checks.interval(startTime, endTime);
        String pattern = Checks.text(repetitionPattern, "Repetition pattern").toUpperCase(Locale.ROOT);
        Set<DayOfWeek> weekdays = EnumSet.noneOf(DayOfWeek.class);

        // Patterns other than DAILY and MONTHLY must contain valid weekday names.
        if (!pattern.equals("DAILY") && !pattern.equals("MONTHLY")) {
            try {
                for (String day : pattern.split(",", -1)) {
                    weekdays.add(DayOfWeek.valueOf(day.strip()));
                }
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Use DAILY, MONTHLY, or weekdays such as MONDAY,WEDNESDAY.");
            }
        }

        List<Availability> slots = new ArrayList<>();

        // Monthly repetition uses the starting date's day of the month.
        // Months without that day are skipped.
        for (LocalDate date = dateFrom; !date.isAfter(dateTo); date = date.plusDays(1)) {
            if (pattern.equals("DAILY") || weekdays.contains(date.getDayOfWeek())
                    || (pattern.equals("MONTHLY") && date.getDayOfMonth() == dateFrom.getDayOfMonth())) {
                slots.add(new Availability(this, date, startTime, endTime));
            }
        }
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("No dates match this repetition pattern.");
        }
        return slots;
    }
}
