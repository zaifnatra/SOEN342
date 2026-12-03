import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

public final class ReferralTest {
    @Test
    void referralChecks() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        Patient patient = new Patient("P1", "Test", "Patient", LocalDate.of(2000, 1, 1), "5145550100", null);
        Patient otherPatient = new Patient("P2", "Other", "Patient", LocalDate.of(2000, 1, 1), "5145550101", null);
        MedicalSpeciality cardiology = new MedicalSpeciality("S1", "Cardiology");
        MedicalSpeciality dermatology = new MedicalSpeciality("S2", "Dermatology");
        HealthcareProfessional target = new HealthcareProfessional("H1", "Alex", "One", "Dr", cardiology, ProfessionalType.Specialist);
        HealthcareProfessional colleague = new HealthcareProfessional("H2", "Sam", "Two", "Dr", cardiology, ProfessionalType.Specialist);
        HealthcareProfessional other = new HealthcareProfessional("H3", "Lee", "Three", "Dr", dermatology, ProfessionalType.Specialist);
        MedicalService service = new MedicalService("M1", "Consultation", true);
        ReferralMapper referrals = new InMemoryReferralMapper();

        Referral professional = referrals.newReferral(patient, other, "normal", "Consultation", target, null);
        Referral speciality = referrals.newReferral(patient, other, "normal", "Consultation", null, cardiology);
        check(professional instanceof ProfessionalReferral, "Factory should create a professional referral");
        check(speciality instanceof SpecialityReferral, "Factory should create a speciality referral");
        check(professional.getTargetProfessional() == target && professional.getTargetSpeciality() == null,
                "Professional referral should have only a professional target");
        check(speciality.getTargetProfessional() == null && speciality.getTargetSpeciality() == cardiology,
                "Specialty referral should have only a specialty target");
        check(referrals.find(professional.getReferralID()) == professional, "Lookup should preserve the referral");
        check(professional.isValidFor(patient, target, service), "Named professional should be accepted");
        check(!professional.isValidFor(patient, colleague, service), "Same specialty is insufficient for a named referral");
        check(speciality.isValidFor(patient, target, service), "Matching specialty should be accepted");
        check(speciality.isValidFor(patient, colleague, service), "Another professional in the specialty should be accepted");
        check(!speciality.isValidFor(patient, other, service), "Different specialty should be rejected");
        check(!professional.isValidFor(otherPatient, target, service), "Professional referral must match the patient");
        check(!speciality.isValidFor(otherPatient, target, service), "Specialty referral must match the patient");
        check(professional.toString().contains(target.getName()), "Display should show the target professional");
        check(speciality.toString().contains(cardiology.getSpecialtyName()), "Display should show the target specialty");

        rejects(() -> referrals.newReferral(patient, other, "normal", "Consultation", null, null));
        rejects(() -> referrals.newReferral(patient, other, "normal", "Consultation", target, cardiology));
        rejects(() -> referrals.newReferral(patient, null, "normal", "Consultation", target, null));
        rejects(() -> referrals.newReferral(patient, null, "normal", "Consultation", null, cardiology));
        check(referrals.findAll().size() == 2, "Invalid requests must not be stored");
        rejects(() -> new ProfessionalReferral("R3", patient, other, "normal", "Consultation", null));
        rejects(() -> new SpecialityReferral("R3", patient, other, "normal", "Consultation", null));
        rejects(() -> new ProfessionalReferral("R3", patient, null, "normal", "Consultation", target));
        rejects(() -> new SpecialityReferral("R3", patient, null, "normal", "Consultation", cardiology));

        ClinicLocation clinic = new ClinicLocation("C1", "Test Clinic");
        Availability slot = new Availability(new ProfessionalSchedule("SC1", target, clinic),
                LocalDate.of(2030, 1, 1), LocalTime.of(9, 0), LocalTime.of(9, 30));
        for (Referral referral : new Referral[]{professional, speciality}) {
            AppointmentMapper appointments = new InMemoryAppointmentMapper();
            rejects(() -> appointments.newAppointment(otherPatient, target, clinic, service, slot, referral));
            Appointment booked = appointments.newAppointment(patient, target, clinic, service, slot, referral);
            check(booked.getReferral() == referral, "Booking should accept either valid referral kind");
        }
        Availability colleagueSlot = new Availability(new ProfessionalSchedule("SC2", colleague, clinic),
                LocalDate.of(2030, 1, 1), LocalTime.of(9, 0), LocalTime.of(9, 30));
        rejects(() -> new InMemoryAppointmentMapper().newAppointment(patient, colleague, clinic, service, colleagueSlot, professional));
        Availability otherSlot = new Availability(new ProfessionalSchedule("SC3", other, clinic),
                LocalDate.of(2030, 1, 1), LocalTime.of(9, 0), LocalTime.of(9, 30));
        rejects(() -> new InMemoryAppointmentMapper().newAppointment(patient, other, clinic, service, otherSlot, speciality));
        System.out.println("Referral tests passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void rejects(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected an invalid referral or booking to be rejected");
    }
}
