
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Represents an availability interval associated with either
 * a healthcare professional's schedule or a resource.
 * Provides period validation and scheduling conflict checks.
 */
public final class Availability {
    private final String availabilityID;
    private final ProfessionalSchedule schedule;
    private final Resource resource;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;

    /**
     * Creates an availability interval for a professional schedule.
     * @param availabilityID unique availability identifier
     * @param schedule associated professional schedule
     * @param date availability date
     * @param startTime interval start time
     * @param endTime interval end time
     * @throws IllegalArgumentException if the supplied information is invalid
     */
    public Availability(String availabilityID, ProfessionalSchedule schedule, LocalDate date, LocalTime startTime,
                        LocalTime endTime) {
        this(availabilityID, schedule, null, date, startTime, endTime);
    }

    /**
     * Creates an availability interval for a professional schedule or resource.
     * @param availabilityID unique availability identifier
     * @param schedule professional schedule, or null for resource availability
     * @param resource resource, or null for professional availability
     * @param date availability date
     * @param startTime interval start time
     * @param endTime interval end time
     * @throws IllegalArgumentException if the identifier or period is invalid,
     *         or if both or neither availability targets are supplied
     */
    public Availability(String availabilityID, ProfessionalSchedule schedule, Resource resource, LocalDate date,
                        LocalTime startTime, LocalTime endTime) {
        this.availabilityID = Checks.text(availabilityID, "Availability ID");

        // Each availability interval must belong to exactly one target.
        if ((schedule == null) == (resource == null)) throw new IllegalArgumentException("Choose a professional schedule or resource.");
        this.schedule = schedule;
        this.resource = resource;
        setPeriod(date, startTime, endTime);
    }

    /** @return unique availability identifier */
    public String getAvailabilityID() {
        return availabilityID;
    }

    /** @return associated professional schedule, or null for resource availability */
    public ProfessionalSchedule getSchedule() {
        return schedule;
    }

    /** @return associated resource, or null for professional availability */
    public Resource getResource() { return resource; }

    /** @return availability date */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Updates the availability date while preserving the time interval.
     * @param date new availability date
     * @throws IllegalArgumentException if the date is invalid
     */
    public void setDate(LocalDate date) {
        setPeriod(date, this.startTime, this.endTime);
    }

    /** @return interval start time */
    public LocalTime getStartTime() {
        return startTime;
    }

    /**
     * Updates the start time and validates the resulting interval.
     * @param startTime new start time
     * @throws IllegalArgumentException if the resulting interval is invalid
     */
    public void setStartTime(LocalTime startTime) {
        setPeriod(this.date, startTime, this.endTime);
    }

    /** @return interval end time */
    public LocalTime getEndTime() {
        return endTime;
    }

    /**
     * Updates the end time and validates the resulting interval.
     * @param endTime new end time
     * @throws IllegalArgumentException if the resulting interval is invalid
     */
    public void setEndTime(LocalTime endTime) {
        setPeriod(this.date, this.startTime, endTime);
    }

    // Validate the whole period before assigning any part of it.
    /**
     * Updates the complete availability period after validation.
     * @param date availability date
     * @param startTime interval start time
     * @param endTime interval end time
     * @throws IllegalArgumentException if the date or time interval is invalid
     */
    public void setPeriod(LocalDate date, LocalTime startTime, LocalTime endTime) {
        Checks.required(date, "Date");
        Checks.interval(startTime, endTime);
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares availability objects using their identifiers.
     * @param other object to compare
     * @return true if both objects represent the same availability
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Availability that && availabilityID.equals(that.availabilityID);
    }

    /**
     * Returns a hash code based on the availability identifier.
     * @return availability identity hash code
     */
    @Override
    public int hashCode() {
        return availabilityID.hashCode();
    }

    /**
     * Creates professional availability with an automatically generated identifier.
     * @param schedule associated professional schedule
     * @param date availability date
     * @param start interval start time
     * @param end interval end time
     * @throws IllegalArgumentException if the supplied information is invalid
     */
    public Availability(ProfessionalSchedule schedule, LocalDate date, LocalTime start, LocalTime end) {
        this(UUID.randomUUID().toString(), schedule, date, start, end);
    }

    /** @return combined availability date and start time */
    public LocalDateTime getStart() {
        return date.atTime(startTime);
    }

    /** @return combined availability date and end time */
    public LocalDateTime getEnd() {
        return date.atTime(endTime);
    }

    /**
     * Checks whether the availability fully contains the requested interval.
     * @param requestedDate requested date
     * @param start requested start time
     * @param end requested end time
     * @return true if the requested interval is fully covered
     */
    public boolean covers(LocalDate requestedDate, LocalTime start, LocalTime end) {
        return date.equals(requestedDate) && !start.isBefore(startTime) && !end.isAfter(endTime);
    }

    /**
     * Checks whether the requested interval overlaps this availability.
     * Adjacent intervals sharing only a boundary are not considered overlapping.
     * @param requestedDate requested date
     * @param start requested start time
     * @param end requested end time
     * @return true if the intervals overlap on the same date
     */
    public boolean overlaps(LocalDate requestedDate, LocalTime start, LocalTime end) {
        return date.equals(requestedDate) && startTime.isBefore(end) && start.isBefore(endTime);
    }

    /**
     * Returns a readable summary of the availability period and its target.
     * @return availability description for display
     */
    @Override
    public String toString() {
        String target = resource != null ? resource.toString() : schedule.getProfessional().getName()
                + " | " + schedule.getProfessional().getSpecialityNames() + " | " + schedule.getClinic().getAddress();
        return date + " " + startTime + "–" + endTime + " | " + target;
    }
}
