import java.time.LocalDate;

public final class SpecialityWaitlistEntry extends WaitlistEntry {
    private final MedicalSpeciality speciality;
    public SpecialityWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to, MedicalSpeciality speciality) {
        this(id, patient, priority, status, from, to, speciality, null);
    }
    public SpecialityWaitlistEntry(String id, Patient patient, int priority, String status, LocalDate from, LocalDate to,
                                    MedicalSpeciality speciality, AdministrativeStaff staff) {
        super(id, patient, priority, status, from, to, staff);
        this.speciality = Checks.required(speciality, "Waitlist target");
    }
    @Override public MedicalSpeciality getSpeciality() { return speciality; }
}
