import java.util.ArrayList;
import java.util.List;

/** Test-only fixtures keep domain-focused tests independent of the SQLite file. */
final class InMemoryAppointmentMapper extends AppointmentMapper {
    private final List<Appointment> rows = new ArrayList<>();
    @Override public List<Appointment> findAll() { return List.copyOf(rows); }
    @Override public Appointment newAppointment(Patient patient, HealthcareProfessional professional, ClinicLocation clinic,
                                                MedicalService service, Availability slot, Referral referral) {
        Appointment appointment = new Appointment("AP" + (rows.size() + 1), patient, professional, clinic, service, slot, referral);
        rows.add(appointment);
        return appointment;
    }
}

final class InMemoryReferralMapper extends ReferralMapper {
    private final List<Referral> rows = new ArrayList<>();
    @Override public Referral find(String id) { return rows.stream().filter(r -> r.getReferralID().equals(id)).findFirst().orElse(null); }
    @Override public List<Referral> findAll() { return List.copyOf(rows); }
    @Override public Referral newReferral(Patient patient, HealthcareProfessional referring, String priority, String reason,
                                          HealthcareProfessional target, MedicalSpeciality specialty) {
        if ((target == null) == (specialty == null)) throw new IllegalArgumentException("Choose exactly one referral target.");
        String id = "R" + (rows.size() + 1);
        Referral r = target != null ? new ProfessionalReferral(id, patient, referring, priority, reason, target)
                : new SpecialityReferral(id, patient, referring, priority, reason, specialty);
        rows.add(r); return r;
    }
}
