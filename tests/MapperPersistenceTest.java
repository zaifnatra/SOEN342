import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class MapperPersistenceTest {
    @TempDir Path directory;

    @Test
    void reloadsAppointmentAndItsForeignKeyRelationshipsAfterReopeningDatabase() {
        Path db = directory.resolve("clinic.db");
        MapperContext first = new MapperContext(db);
        Patient patient = first.patientMapper.createPatient(Map.of("firstName", "Jordan", "lastName", "Lee",
                "dateOfBirth", "2000-01-01", "phoneNumber", "5145550100"), null);
        MedicalSpeciality specialty = first.medicalSpecialityMapper.findOrCreate("Cardiology");
        HealthcareProfessional professional = first.healthcareProfessionalMapper.findOrCreate("Alex", "One", "Dr", specialty, ProfessionalType.Specialist);
        ClinicLocation clinic = first.clinicLocationMapper.findOrCreate("Main Clinic");
        ProfessionalSchedule schedule = first.professionalScheduleMapper.findOrCreate(professional, clinic);
        MedicalService service = first.medicalServiceMapper.find("MS1");
        assertThrows(IllegalArgumentException.class, () -> first.referralMapper.newReferral(patient, professional,
                "normal", "", professional, null));
        assertTrue(first.referralMapper.findAll().isEmpty(), "Invalid referral must not be inserted");
        Availability slot = schedule.makeAvailability(LocalDate.of(2030, 1, 15), LocalDate.of(2030, 1, 15),
                "DAILY", LocalTime.of(9, 0), LocalTime.of(9, 30)).get(0);
        first.availabilityMapper.addAll(java.util.List.of(slot));
        Appointment saved = first.appointmentMapper.newAppointment(patient, professional, clinic, service, slot, null);

        MapperContext reopened = new MapperContext(db);
        Appointment loaded = reopened.appointmentMapper.findAll().get(0);
        assertEquals(saved.getAppointmentID(), loaded.getAppointmentID());
        assertEquals(patient.getPatientID(), loaded.getPatient().getPatientID());
        assertEquals(professional.getProfessionalID(), loaded.getProfessional().getProfessionalID());
        assertEquals(clinic.getLocationID(), loaded.getClinic().getLocationID());
        assertEquals(service.getServiceID(), loaded.getService().getServiceID());
        assertEquals(slot.getAvailabilityID(), loaded.getSlot().getAvailabilityID());
        assertNull(loaded.getReferral());

        reopened.appointmentMapper.updateStatus(loaded.getAppointmentID(), "cancelled");
        assertFalse(reopened.appointmentMapper.hasConflict(professional.getProfessionalID(), slot.getDate(),
                slot.getStartTime(), slot.getEndTime()));
        assertEquals(1, reopened.availabilityMapper.findAvailable(professional.getProfessionalID(),
                clinic.getLocationID(), slot.getStart(), slot.getEnd()).size());
        Appointment replacement = reopened.appointmentMapper.newAppointment(loaded.getPatient(), loaded.getProfessional(),
                loaded.getClinic(), loaded.getService(), loaded.getSlot(), null);
        assertTrue(replacement.isConfirmed(), "A cancelled booking must allow the slot to be booked again");
    }
}
