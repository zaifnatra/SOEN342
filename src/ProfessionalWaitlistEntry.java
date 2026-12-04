import java.time.LocalDate;

public final class ProfessionalWaitlistEntry extends WaitlistEntry {
    private final HealthcareProfessional professional;
    public ProfessionalWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, HealthcareProfessional professional) {
        this(id, patient, priority, status, from, to, professional, null);
    }
    public ProfessionalWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to,
                                    HealthcareProfessional professional, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);
        this.professional = Checks.required(professional, "Waitlist target");
    }
    @Override public HealthcareProfessional getProfessional() { return professional; }
}
