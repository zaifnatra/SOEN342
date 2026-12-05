
import java.time.LocalDate;

/**
 * Abstract representation of a patient's request to join a waiting list.
 * Supports matching availability by professional, specialty and date range.
 */
public abstract class WaitlistEntry {
    private final String entryID;
    private final Patient patient;
    private final AdministrativeStaff staff;
    private final int priority;
    private final String status;
    private final LocalDate dateFrom;
    private final LocalDate dateTo;

    /**
     * Initializes the information shared by all waitlist entry types.
     *
     * @param id unique waitlist entry identifier
     * @param patient patient joining the waiting list
     * @param priority priority from 1 (urgent) to 3 (normal)
     * @param status current waitlist status
     * @param from optional starting date
     * @param to optional ending date
     * @param staff administrative staff member, or null
     * @throws IllegalArgumentException if required information,
     *         priority or date range is invalid
     */
    protected WaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, AdministrativeStaff staff) {
        this.staff = staff;
        this.entryID = Checks.text(id, "Waitlist ID");
        this.patient = Checks.required(patient, "Patient");
        if (priority < 1 || priority > 3) throw new IllegalArgumentException("Priority must be 1 (urgent), 2 or 3 (normal).");

        // If either date is supplied, both dates must form a valid range.
        if (from != null || to != null) Checks.dateRange(from, to);
        this.priority = priority;
        this.status = status;
        this.dateFrom = from;
        this.dateTo = to;
    }

    /** @return unique waitlist entry identifier */
    public String getEntryID() { return entryID; }

    /** @return associated administrative staff member, or null */
    public AdministrativeStaff getStaff() { return staff; }

    /** @return patient associated with the waitlist entry */
    public Patient getPatient() { return patient; }

    /** @return waitlist priority from 1 to 3 */
    public int getPriority() { return priority; }

    /** @return current waitlist status */
    public String getStatus() { return status; }

    /** @return earliest requested date, or null if unrestricted */
    public LocalDate getDateFrom() { return dateFrom; }

    /** @return latest requested date, or null if unrestricted */
    public LocalDate getDateTo() { return dateTo; }

    /**
     * Retrieves the professional targeted by the entry.
     * Subclasses may override this method to specify a target.
     * @return target professional, or null if unrestricted
     */
    public HealthcareProfessional getProfessional() { return null; }

    /**
     * Retrieves the specialty targeted by the entry.
     * Subclasses may override this method to specify a target.
     * @return target specialty, or null if unrestricted
     */
    public MedicalSpeciality getSpeciality() { return null; }

    /**
     * Determines whether a professional availability slot satisfies
     * the criteria of this active waitlist entry.
     * Date boundaries are inclusive, and null targets impose no restriction.
     * This method does not independently check booking conflicts or referrals.
     *
     * @param slot availability slot to evaluate
     * @return true if the slot matches the waitlist criteria
     */
    public boolean matches(Availability slot) {
        return status.equals("waiting") && slot.getSchedule() != null
                && (dateFrom == null || (!slot.getDate().isBefore(dateFrom) && !slot.getDate().isAfter(dateTo)))
                && (getProfessional() == null || getProfessional().equals(slot.getSchedule().getProfessional()))
                && (getSpeciality() == null || slot.getSchedule().getProfessional().hasSpeciality(getSpeciality()));
    }

    /**
     * Returns a readable summary of the waitlist entry.
     * @return patient, target, date range, priority and status
     */
    @Override public String toString() {
        Object target = getProfessional() != null ? getProfessional() : getSpeciality() != null ? getSpeciality() : "Any professional";
        return patient + " | " + target + " | " + (dateFrom == null ? "Any date" : dateFrom + " to " + dateTo) + " | Priority " + priority + " | " + status;
    }
}
