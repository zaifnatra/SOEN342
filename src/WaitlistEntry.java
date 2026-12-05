import java.time.LocalDate;

public abstract class WaitlistEntry {
    private final String entryID;
    private final Patient patient;
    private final AdministrativeStaff staff;
    private final int priority;
    private final String status;
    private final LocalDate dateFrom;
    private final LocalDate dateTo;

    protected WaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, AdministrativeStaff staff) {
        this.staff = staff;
        this.entryID = Checks.text(id, "Waitlist ID");
        this.patient = Checks.required(patient, "Patient");
        if (priority < 1 || priority > 3) throw new IllegalArgumentException("Priority must be 1 (urgent), 2 or 3 (normal).");
        if (from != null || to != null) Checks.dateRange(from, to);
        this.priority = priority;
        this.status = status;
        this.dateFrom = from;
        this.dateTo = to;
    }

    public String getEntryID() { return entryID; }
    public AdministrativeStaff getStaff() { return staff; }
    public Patient getPatient() { return patient; }
    public int getPriority() { return priority; }
    public String getStatus() { return status; }
    public LocalDate getDateFrom() { return dateFrom; }
    public LocalDate getDateTo() { return dateTo; }
    public HealthcareProfessional getProfessional() { return null; }
    public MedicalSpeciality getSpeciality() { return null; }
    public boolean matches(Availability slot) {
        return status.equals("waiting") && slot.getSchedule() != null
                && (dateFrom == null || (!slot.getDate().isBefore(dateFrom) && !slot.getDate().isAfter(dateTo)))
                && (getProfessional() == null || getProfessional().equals(slot.getSchedule().getProfessional()))
                && (getSpeciality() == null || slot.getSchedule().getProfessional().hasSpeciality(getSpeciality()));
    }
    @Override public String toString() {
        Object target = getProfessional() != null ? getProfessional() : getSpeciality() != null ? getSpeciality() : "Any professional";
        return patient + " | " + target + " | " + (dateFrom == null ? "Any date" : dateFrom + " to " + dateTo) + " | Priority " + priority + " | " + status;
    }
}
