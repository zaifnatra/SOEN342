
import java.time.LocalDate;

/**
 * Represents a waitlist request targeting a specific healthcare professional,
 * optionally restricted to a requested date range.
 */
public final class ProfessionalWaitlistEntry extends WaitlistEntry {
    private final HealthcareProfessional professional;

    /**
     * Creates a professional waitlist entry without an associated staff member.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from optional earliest requested date
     * @param to optional latest requested date
     * @param professional requested healthcare professional
     * @throws IllegalArgumentException if required information is invalid
     */
    public ProfessionalWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, HealthcareProfessional professional) {
        this(id, patient, priority, status, from, to, professional, null);
    }

    /**
     * Creates a professional waitlist entry with an optional staff association.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from optional earliest requested date
     * @param to optional latest requested date
     * @param professional requested healthcare professional
     * @param staff associated administrative staff member, or null
     * @throws IllegalArgumentException if required information is invalid
     */
    public ProfessionalWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to,
                                    HealthcareProfessional professional, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);
        this.professional = Checks.required(professional, "Waitlist target");
    }

    /**
     * Retrieves the professional targeted by this waitlist entry.
     * @return requested healthcare professional
     */
    @Override public HealthcareProfessional getProfessional() { return professional; }
}
