import java.time.LocalDate;

public final class DateRangeWaitlistEntry extends WaitlistEntry {
    public DateRangeWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to) {
        this(id, patient, priority, status, from, to, null);
    }
    public DateRangeWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);
        Checks.dateRange(from, to);
    }
}
