
import java.time.LocalDate;

/**
 * Represents a waitlist request for an appointment within a specified
 * date range, without restricting the professional or specialty.
 */
public final class DateRangeWaitlistEntry extends WaitlistEntry {

    /**
     * Creates a date-range waitlist entry without an associated staff member.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from earliest requested date
     * @param to latest requested date
     * @throws IllegalArgumentException if required information is invalid
     */
    public DateRangeWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to) {
        this(id, patient, priority, status, from, to, null);
    }

    /**
     * Creates a date-range waitlist entry with an optional staff association.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from earliest requested date
     * @param to latest requested date
     * @param staff associated administrative staff member, or null
     * @throws IllegalArgumentException if required information or date range is invalid
     */
    public DateRangeWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);

        // Unlike other waitlist types, a date-range entry requires both dates.
        Checks.dateRange(from, to);
    }
}
