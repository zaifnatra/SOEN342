
import java.time.LocalDate;

/**
 * Represents a waitlist request targeting a specific medical specialty,
 * optionally restricted to a requested date range.
 */
public final class SpecialityWaitlistEntry extends WaitlistEntry {
    private final MedicalSpeciality speciality;

    /**
     * Creates a specialty waitlist entry without an associated staff member.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from optional earliest requested date
     * @param to optional latest requested date
     * @param speciality requested medical specialty
     * @throws IllegalArgumentException if required information is invalid
     */
    public SpecialityWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, MedicalSpeciality speciality) {
        this(id, patient, priority, status, from, to, speciality, null);
    }

    /**
     * Creates a specialty waitlist entry with an optional staff association.
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority waitlist priority from 1 to 3
     * @param status current waitlist status
     * @param from optional earliest requested date
     * @param to optional latest requested date
     * @param speciality requested medical specialty
     * @param staff associated administrative staff member, or null
     * @throws IllegalArgumentException if required information is invalid
     */
    public SpecialityWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to,
                                    MedicalSpeciality speciality, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);
        this.speciality = Checks.required(speciality, "Waitlist target");
    }

    /**
     * Retrieves the medical specialty targeted by this waitlist entry.
     * @return requested medical specialty
     */
    @Override public MedicalSpeciality getSpeciality() { return speciality; }
}
