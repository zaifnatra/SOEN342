import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class ClinicWorkflowTest {
    @TempDir Path directory;
    MapperContext m;
    Patient patient;
    Patient waiting;
    HealthcareProfessional professional;
    HealthcareProfessional other;
    ClinicLocation clinic;
    MedicalSpeciality speciality;
    Availability slot;
    Availability later;

    @BeforeEach void setup() {
        m = new MapperContext(directory.resolve("clinic.db"));
        patient = patient("One");
        waiting = patient("Two");
        speciality = m.medicalSpecialityMapper.findOrCreate("Cardiology");
        professional = m.healthcareProfessionalMapper.findOrCreate("Alex", "One", "Dr", speciality, ProfessionalType.Specialist);
        other = m.healthcareProfessionalMapper.findOrCreate("Sam", "Two", "Dr", speciality, ProfessionalType.Specialist);
        clinic = m.clinicLocationMapper.findOrCreate("Main Clinic");
        slot = slot(professional, clinic, 9);
        later = slot(professional, clinic, 10);
    }

    Patient patient(String name) {
        return new RegisterPatientController(m.patientMapper).registerPatient(Map.of("firstName", name, "lastName", "Patient",
                "dateOfBirth", "2000-01-01", "phoneNumber", "5145550100"), null);
    }

    Availability slot(HealthcareProfessional p, ClinicLocation c, int hour) {
        return slot(p, c, LocalDate.of(2030, 1, 15), hour);
    }

    Availability slot(HealthcareProfessional p, ClinicLocation c, LocalDate date, int hour) {
        var schedule = m.professionalScheduleMapper.findOrCreate(p, c);
        var s = new Availability(schedule, date, LocalTime.of(hour, 0), LocalTime.of(hour, 30));
        m.availabilityMapper.addAll(List.of(s));
        return s;
    }

    Appointment book(Patient p, Availability s) {
        return m.appointmentMapper.newAppointment(p, s.getSchedule().getProfessional(), s.getSchedule().getClinic(),
                m.medicalServiceMapper.find("MS1"), s, null);
    }

    WaitlistEntry join(Patient p, HealthcareProfessional target, MedicalSpeciality specialty, int priority) {
        return m.waitlistEntryMapper.join(p, target, specialty, slot.getDate(), slot.getDate(), priority);
    }

    MapperContext reopen() { return new MapperContext(directory.resolve("clinic.db")); }

    @Test void cancellationKeepsHistoryAndListsEligiblePatientsByPriorityThenArrival() {
        Appointment booked = book(patient, slot);
        Patient urgent = patient("Urgent");
        Patient conflicting = patient("Conflicting");
        Patient samePriority = patient("Same priority");
        join(waiting, professional, null, 3);
        join(urgent, null, speciality, 1);
        join(samePriority, null, null, 1);
        book(conflicting, slot(other, clinic, 9));
        join(conflicting, professional, null, 1);
        List<WaitlistEntry> eligible = m.appointmentMapper.cancelAppointment(booked.getAppointmentID());
        assertEquals(List.of(urgent, samePriority, waiting), eligible.stream().map(WaitlistEntry::getPatient).toList());
        MapperContext reloaded = reopen();
        assertEquals("cancelled", reloaded.appointmentMapper.find(booked.getAppointmentID()).getStatus());
        assertEquals(4, reloaded.waitlistEntryMapper.findWaiting().size());
        Appointment replacement = book(urgent, slot);
        assertTrue(replacement.isConfirmed());
        assertFalse(reopen().waitlistEntryMapper.findWaiting().stream().anyMatch(e -> e.getPatient().equals(urgent)));
    }

    @Test void cancellationSuggestsEachPatientOnceUsingTheirHighestPriorityRequest() {
        Appointment booked = book(patient, slot);
        join(waiting, professional, null, 3);
        Patient otherWaiting = patient("Other waiting");
        join(otherWaiting, professional, null, 2);
        WaitlistEntry urgent = join(waiting, null, speciality, 1);
        join(waiting, null, null, 1);

        List<WaitlistEntry> eligible = m.appointmentMapper.cancelAppointment(booked.getAppointmentID());

        assertEquals(List.of(waiting, otherWaiting), eligible.stream().map(WaitlistEntry::getPatient).toList());
        assertEquals(urgent.getEntryID(), eligible.get(0).getEntryID());
        assertEquals(4, reopen().waitlistEntryMapper.findWaiting().size());
        book(waiting, slot);
        assertEquals(List.of(otherWaiting), reopen().waitlistEntryMapper.findWaiting().stream()
                .map(WaitlistEntry::getPatient).toList());
    }

    @Test void specialtyCancellationRequiresAMatchingReferralForWaitlistedPatients() {
        var service = m.medicalServiceMapper.find("MS2");
        var referral = m.referralMapper.newReferral(patient, other, "normal", "Reason", professional, null);
        Appointment booked = m.appointmentMapper.newAppointment(patient, professional, clinic, service, slot, referral);
        join(waiting, professional, null, 1);
        Patient eligible = patient("Eligible");
        join(eligible, null, speciality, 3);
        m.referralMapper.newReferral(eligible, other, "normal", "Reason", null, speciality);
        assertEquals(List.of(eligible), m.appointmentMapper.cancelAppointment(booked.getAppointmentID()).stream()
                .map(WaitlistEntry::getPatient).toList());
    }

    @Test void reschedulePreservesIdentityAndRejectsConflictsWithoutChangingOriginal() {
        Appointment a = book(patient, slot);
        Appointment occupied = book(waiting, later);
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), later));
        assertEquals(slot.getAvailabilityID(), reopen().appointmentMapper.find(a.getAppointmentID()).getSlot().getAvailabilityID());
        m.appointmentMapper.cancelAppointment(occupied.getAppointmentID());
        Appointment moved = m.appointmentMapper.reschedule(a.getAppointmentID(), later);
        assertEquals(a.getAppointmentID(), moved.getAppointmentID());
        assertEquals(later.getAvailabilityID(), reopen().appointmentMapper.find(a.getAppointmentID()).getSlot().getAvailabilityID());
        assertTrue(book(waiting, slot).isConfirmed());
    }

    @Test void rescheduleRejectsPatientConflictAndDifferentClinicOrProfessional() {
        Appointment a = book(patient, slot);
        book(patient, slot(other, clinic, 10));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), later));
        var second = m.clinicLocationMapper.findOrCreate("Second Clinic");
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), slot(professional, second, 11)));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), slot(other, clinic, 12)));
        assertEquals(slot.getAvailabilityID(), m.appointmentMapper.find(a.getAppointmentID()).getSlot().getAvailabilityID());
    }

    @Test void rescheduleFulfillsOnlyMatchingWaitlistRequestsAfterSuccess() throws Exception {
        Appointment original = book(patient, slot);
        LocalDate newDate = slot.getDate().plusDays(1);
        Availability newSlot = slot(professional, clinic, newDate, 9);
        Appointment occupied = book(waiting, newSlot);
        var byProfessional = m.waitlistEntryMapper.join(patient, professional, null, null, null, 3);
        var bySpeciality = m.waitlistEntryMapper.join(patient, null, speciality, newDate, newDate, 3);
        var byDate = m.waitlistEntryMapper.join(patient, null, null, newDate, newDate, 3);
        var differentDate = join(patient, null, null, 3);
        var differentProfessional = m.waitlistEntryMapper.join(patient, other, null, null, null, 3);
        var differentPatient = m.waitlistEntryMapper.join(waiting, professional, null, null, null, 3);

        assertThrows(IllegalArgumentException.class,
                () -> m.appointmentMapper.reschedule(original.getAppointmentID(), newSlot));
        assertEquals(6, reopen().waitlistEntryMapper.findWaiting().size());
        assertEquals(slot.getAvailabilityID(), reopen().appointmentMapper.find(original.getAppointmentID()).getSlot().getAvailabilityID());

        m.appointmentMapper.cancelAppointment(occupied.getAppointmentID());
        Appointment moved = m.appointmentMapper.reschedule(original.getAppointmentID(), newSlot);
        assertEquals(original.getAppointmentID(), moved.getAppointmentID());
        MapperContext reopened = reopen();
        assertEquals(newSlot.getAvailabilityID(), reopened.appointmentMapper.find(original.getAppointmentID()).getSlot().getAvailabilityID());
        assertEquals(List.of(differentDate.getEntryID(), differentProfessional.getEntryID(), differentPatient.getEntryID()),
                reopened.waitlistEntryMapper.findWaiting().stream().map(WaitlistEntry::getEntryID).toList());
        try (var db = reopened.connection.getConnection();
             var query = db.prepareStatement("SELECT status FROM WaitlistEntry WHERE entryID=?")) {
            for (var entry : List.of(byProfessional, bySpeciality, byDate)) {
                query.setString(1, entry.getEntryID());
                try (var rows = query.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals("booked", rows.getString("status"));
                }
            }
        }
    }

    @Test void consultationAndFollowUpSurviveRestartWithoutCreatingAnotherAppointment() {
        LocalDate yesterday = LocalDate.now(java.time.ZoneId.of("America/Montreal")).minusDays(1);
        Appointment a = book(patient, slot(professional, clinic, yesterday, 9));
        Consultation c = m.consultationMapper.newConsultation(a.getAppointmentID(), professional.getProfessionalID(),
                "Observations", "Diagnosis", "Treatment", "", "Notes");
        m.consultationMapper.requestFollowUp(c.consultationID(), professional.getProfessionalID(), "Review in two weeks");
        MapperContext reloaded = reopen();
        Consultation loaded = reloaded.consultationMapper.find(c.consultationID());
        assertEquals("Review in two weeks", loaded.followUpRequirements());
        assertEquals("Notes", loaded.additionalInformation());
        assertEquals(patient, loaded.record().patient());
        assertEquals(1, reloaded.appointmentMapper.findAll().size());
        assertEquals(1, reloaded.consultationMapper.clinicalRecord(patient.getPatientID(), professional.getProfessionalID()).size());
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.cancelAppointment(a.getAppointmentID()));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), later));
    }

    @Test void consultationRejectsWrongProfessionalInvalidDetailsDuplicatesAndCancelledAppointments() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/Montreal"));
        Appointment a = book(patient, slot(professional, clinic, today, 0));
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(a.getAppointmentID(), other.getProfessionalID(), "Notes", "", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(a.getAppointmentID(), professional.getProfessionalID(), " ", "", "", "", ""));
        assertNull(m.consultationMapper.forAppointment(a.getAppointmentID()));
        var c = m.consultationMapper.newConsultation(a.getAppointmentID(), professional.getProfessionalID(), "Notes", "", "", "", "");
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(a.getAppointmentID(), professional.getProfessionalID(), "Other", "", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.requestFollowUp(c.consultationID(), other.getProfessionalID(), "Review"));
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.requestFollowUp(c.consultationID(), professional.getProfessionalID(), " "));
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.clinicalRecord(patient.getPatientID(), other.getProfessionalID()));
        Appointment cancelled = book(waiting, later);
        m.appointmentMapper.cancelAppointment(cancelled.getAppointmentID());
        assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(cancelled.getAppointmentID(), professional.getProfessionalID(), "Notes", "", "", "", ""));
    }

    @Test void futureConsultationsAreRejectedWithoutBlockingBookingChanges() {
        var futureStart = java.time.LocalDateTime.now(java.time.ZoneId.of("America/Montreal"))
                .plusHours(2).withMinute(0).withSecond(0).withNano(0);
        for (LocalDate date : List.of(futureStart.toLocalDate(), futureStart.toLocalDate().plusDays(1))) {
            Availability future = slot(professional, clinic, date, futureStart.getHour());
            Appointment a = book(patient, future);
            var error = assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(
                    a.getAppointmentID(), professional.getProfessionalID(), "Notes", "", "", "", ""));
            assertEquals("A consultation cannot be recorded before the appointment starts.", error.getMessage());
            assertThrows(IllegalArgumentException.class, () -> m.consultationMapper.newConsultation(
                    a, m.clinicalRecordMapper.findForPatient(patient.getPatientID()), "Notes", "", "", "", ""));
            MapperContext reopened = reopen();
            assertNull(reopened.consultationMapper.forAppointment(a.getAppointmentID()));
            Availability replacement = slot(professional, clinic, date.plusDays(2), futureStart.getHour());
            reopened.appointmentMapper.reschedule(a.getAppointmentID(), replacement);
            reopened.appointmentMapper.cancelAppointment(a.getAppointmentID());
            assertEquals("cancelled", reopen().appointmentMapper.find(a.getAppointmentID()).getStatus());
        }
    }

    @Test void waitlistTargetsDatesPriorityRemovalAndDuplicatesArePersisted() {
        WaitlistEntry entry = join(waiting, professional, null, 3);
        assertInstanceOf(ProfessionalWaitlistEntry.class, reopen().waitlistEntryMapper.findWaiting().get(0));
        assertThrows(IllegalArgumentException.class, () -> join(waiting, professional, null, 2));
        assertThrows(IllegalArgumentException.class, () -> join(patient, professional, speciality, 2));
        assertThrows(IllegalArgumentException.class, () -> join(patient, null, null, 0));
        assertThrows(IllegalArgumentException.class, () -> m.waitlistEntryMapper.join(patient, null, null, slot.getDate(), slot.getDate().minusDays(1), 3));
        m.waitlistEntryMapper.changePriority(entry.getEntryID(), 1);
        assertEquals(1, reopen().waitlistEntryMapper.findWaiting().get(0).getPriority());
        m.waitlistEntryMapper.remove(entry.getEntryID());
        assertTrue(reopen().waitlistEntryMapper.findWaiting().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> m.waitlistEntryMapper.changePriority(entry.getEntryID(), 2));
    }

    @Test void wrongWaitlistTargetsAndDatesDoNotMatchCancellation() {
        Appointment a = book(patient, slot);
        join(waiting, other, null, 1);
        join(waiting, null, m.medicalSpecialityMapper.findOrCreate("Dermatology"), 1);
        m.waitlistEntryMapper.join(waiting, null, null, slot.getDate().plusDays(1), slot.getDate().plusDays(2), 1);
        assertTrue(m.appointmentMapper.cancelAppointment(a.getAppointmentID()).isEmpty());
    }

    @Test void arrivalIsIdempotentAndBlocksCancellationAndRescheduling() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/Montreal"));
        Availability todaySlot = slot(professional, clinic, today, 11);
        Availability laterToday = slot(professional, clinic, today, 12);
        Appointment a = book(patient, todaySlot);
        m.appointmentMapper.registerArrival(a.getAppointmentID());
        m.appointmentMapper.registerArrival(a.getAppointmentID());
        assertTrue(reopen().appointmentMapper.hasArrived(a.getAppointmentID()));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.cancelAppointment(a.getAppointmentID()));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), laterToday));
        Appointment b = book(waiting, laterToday);
        m.appointmentMapper.cancelAppointment(b.getAppointmentID());
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.registerArrival(b.getAppointmentID()));
    }

    @Test void arrivalRejectsPastAndFutureDatesWithoutChangingTheBooking() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/Montreal"));
        for (LocalDate date : List.of(today.minusDays(1), today.plusDays(1))) {
            Appointment a = book(patient, slot(professional, clinic, date, 11));
            var error = assertThrows(IllegalArgumentException.class,
                    () -> m.appointmentMapper.registerArrival(a.getAppointmentID()));
            assertEquals("Arrival can only be registered on the appointment date.", error.getMessage());
            MapperContext reopened = reopen();
            assertFalse(reopened.appointmentMapper.hasArrived(a.getAppointmentID()));
            assertTrue(reopened.appointmentMapper.find(a.getAppointmentID()).isConfirmed());
            reopened.appointmentMapper.reschedule(a.getAppointmentID(), slot(professional, clinic, date, 12));
            reopened.appointmentMapper.cancelAppointment(a.getAppointmentID());
        }
    }

    @Test void scheduleDeletionPreservesAppointmentHistoryAndRejectsCrossClinicOverlap() {
        Appointment a = book(patient, slot);
        m.appointmentMapper.cancelAppointment(a.getAppointmentID());
        assertThrows(IllegalArgumentException.class, () -> m.availabilityMapper.remove(slot.getAvailabilityID()));
        var second = m.clinicLocationMapper.findOrCreate("Second Clinic");
        assertThrows(IllegalArgumentException.class, () -> slot(professional, second, 10));
        m.availabilityMapper.remove(later.getAvailabilityID());
        assertNull(reopen().availabilityMapper.find(later.getAvailabilityID()));
        assertTrue(slot(professional, second, 10).getSchedule().getClinic().equals(second));
    }

    @Test void professionalEditsPersistWithoutInvalidatingExistingReferrals() {
        var referral = m.referralMapper.newReferral(patient, other, "normal", "Reason", null, speciality);
        m.appointmentMapper.newAppointment(patient, professional, clinic, m.medicalServiceMapper.find("MS2"), slot, referral);
        var dermatology = m.medicalSpecialityMapper.findOrCreate("Dermatology");
        assertThrows(IllegalArgumentException.class, () -> m.healthcareProfessionalMapper.update(professional.getProfessionalID(), "Alex", "One", "Dr", dermatology, ProfessionalType.Specialist));
        m.healthcareProfessionalMapper.update(professional.getProfessionalID(), "Alex", "Updated", "Dr.", speciality, ProfessionalType.Specialist);
        assertEquals("Updated", reopen().appointmentMapper.findAll().get(0).getProfessional().getLastName());
        assertThrows(IllegalArgumentException.class, () -> m.healthcareProfessionalMapper.update(professional.getProfessionalID(), "Sam", "Two", "Dr", speciality, ProfessionalType.Specialist));
    }

    @Test void patientSearchSupportsEachDocumentedField() {
        Patient insured = m.patientMapper.createPatient(Map.of("firstName", "Jordan", "lastName", "Smith",
                "dateOfBirth", "1999-02-03", "phoneNumber", "4381234567"), new InsuranceInformation("ABCD1234", "RAMQ"));
        for (String query : List.of("jOR", "smi", "1999-02-03", "4381234567", "abcd1234"))
            assertEquals(List.of(insured), m.patientMapper.search(query));
    }

    @Test void transactionFailureRollsBackWritesAndCachedObjects() {
        assertThrows(IllegalArgumentException.class, () -> m.transaction(() -> {
            m.patientMapper.createPatient(Map.of("firstName", "Rollback", "lastName", "Test",
                    "dateOfBirth", "2000-01-01", "phoneNumber", "123"), null);
            throw new IllegalArgumentException("Stop");
        }));
        assertTrue(reopen().patientMapper.search("Rollback").isEmpty());
        assertTrue(m.patientMapper.search("Rollback").isEmpty());
    }

    @Test void resourcesMustBeAvailableAndCannotBeDoubleBookedAcrossProfessionals() {
        Resource room = m.resourceMapper.create("Room 1", "Room");
        var service = m.medicalServiceMapper.find("MS1");
        m.resourceMapper.requireForService(service, room);
        assertThrows(IllegalArgumentException.class, () -> book(patient, slot));
        m.resourceMapper.addAvailability(room, slot.getDate(), LocalTime.of(8, 0), LocalTime.of(12, 0));
        Appointment a = book(patient, slot);
        Availability otherSlot = slot(other, clinic, 9);
        assertThrows(IllegalArgumentException.class, () -> book(waiting, otherSlot));
        assertEquals(1, reopen().appointmentMapper.findAll().size());
        assertThrows(IllegalArgumentException.class, () -> m.resourceMapper.requireForService(service, m.resourceMapper.create("Room 2", "Room")));
        m.appointmentMapper.cancelAppointment(a.getAppointmentID());
        assertTrue(book(waiting, otherSlot).isConfirmed());
        assertEquals(List.of(room), reopen().resourceMapper.forService(service));
    }

    @Test void rescheduleChecksAndMovesResourceReservations() {
        Resource room = m.resourceMapper.create("Equipment", "Equipment");
        m.resourceMapper.requireForService(m.medicalServiceMapper.find("MS1"), room);
        m.resourceMapper.addAvailability(room, slot.getDate(), LocalTime.of(9, 0), LocalTime.of(10, 30));
        Appointment a = book(patient, slot);
        Appointment b = book(waiting, slot(other, clinic, 10));
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.reschedule(a.getAppointmentID(), later));
        m.appointmentMapper.cancelAppointment(b.getAppointmentID());
        m.appointmentMapper.reschedule(a.getAppointmentID(), later);
        assertTrue(book(waiting, slot(other, clinic, 9)).isConfirmed());
        assertThrows(IllegalArgumentException.class, () -> book(patient("Late"), slot(professional, clinic, 11)));
    }

    @Test void nestedAvailabilityWriteDoesNotCommitAnOuterFailedTransaction() {
        assertThrows(IllegalArgumentException.class, () -> m.transaction(() -> {
            slot(professional, clinic, 12);
            throw new IllegalArgumentException("Stop");
        }));
        assertEquals(2, reopen().availabilityMapper.findAll().size());
        assertEquals(2, m.availabilityMapper.findAll().size());
    }

    String console(String commands) {
        var output = new java.io.ByteArrayOutputStream();
        java.io.PrintStream prior = System.out;
        try (var stream = new java.io.PrintStream(output)) {
            System.setOut(stream);
            new Console(m, new java.util.Scanner(commands)).run();
        } finally { System.setOut(prior); }
        return output.toString(java.nio.charset.StandardCharsets.UTF_8);
    }

    @Test void consoleBookingOffersWaitlistWhenAllSlotsAreBooked() {
        book(patient, slot);
        book(patient, later);
        int patientIndex = m.patientMapper.findAll().indexOf(waiting) + 1;
        int professionalIndex = m.healthcareProfessionalMapper.findAll().indexOf(professional) + 1;
        String output = console("6\n" + patientIndex + "\n1\n1\n" + professionalIndex + "\n\n1\n0\n");

        assertFalse(output.contains("Error:"), output);
        assertTrue(output.contains("No appointment slots are available."));
        assertFalse(output.contains("Patient — choose"), "Booking must reuse the selected patient");
        WaitlistEntry entry = reopen().waitlistEntryMapper.findWaiting().get(0);
        assertEquals(waiting, entry.getPatient());
        assertEquals(professional, entry.getProfessional());
        assertEquals(1, entry.getPriority());
        assertNotNull(entry.getStaff());
        assertEquals(2, reopen().appointmentMapper.findAll().size());
    }

    @Test void consolePatientCanJoinWaitlistWhenListedSlotsDoNotSuit() {
        int patientIndex = m.patientMapper.findAll().indexOf(patient) + 1;
        String output = console("20\n3\n" + patientIndex
                + "\n1\n1\n0\n1\n3\n2030-01-16\n2030-01-16\n0\n");

        assertFalse(output.contains("Error:"), output);
        assertTrue(output.contains("0 = no suitable slot"));
        assertFalse(output.contains("Priority (1 urgent"));
        WaitlistEntry entry = reopen().waitlistEntryMapper.findWaiting().get(0);
        assertEquals(patient, entry.getPatient());
        assertEquals(LocalDate.of(2030, 1, 16), entry.getDateFrom());
        assertEquals(3, entry.getPriority());
        assertNull(entry.getStaff());
        assertTrue(reopen().appointmentMapper.findAll().isEmpty());
    }

    @Test void consoleBookingCanReturnWithoutJoiningWaitlist() {
        String output = console("6\n1\n0\n2\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertTrue(reopen().waitlistEntryMapper.findWaiting().isEmpty());
        assertTrue(reopen().appointmentMapper.findAll().isEmpty());

        book(patient, slot);
        book(patient, later);
        output = console("6\n1\n2\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertTrue(output.contains("No appointment slots are available."));
        assertTrue(reopen().waitlistEntryMapper.findWaiting().isEmpty());
        assertEquals(2, reopen().appointmentMapper.findAll().size());
    }

    @Test void consoleBookingWaitlistStillChecksMatchingAvailability() {
        int professionalIndex = m.healthcareProfessionalMapper.findAll().indexOf(professional) + 1;
        String output = console("6\n1\n0\n1\n1\n" + professionalIndex + "\n\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertTrue(output.contains("Matching availability found."));
        assertTrue(reopen().waitlistEntryMapper.findWaiting().isEmpty());
        assertTrue(reopen().appointmentMapper.findAll().isEmpty());
    }

    @Test void consoleBookingStillBooksASelectedSlot() {
        int patientIndex = m.patientMapper.findAll().indexOf(patient) + 1;
        String output = console("6\n" + patientIndex + "\n1\n1\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertTrue(output.contains("Appointment confirmed:"));
        assertEquals(patient, reopen().appointmentMapper.findAll().get(0).getPatient());
        assertTrue(reopen().waitlistEntryMapper.findWaiting().isEmpty());
    }

    @Test void consoleProfessionalCanCreateReferralConsultationAndFollowUp() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/Montreal"));
        Appointment appointment = book(patient, slot(professional, clinic, today, 0));
        int patientIndex = m.patientMapper.findAll().indexOf(patient) + 1;
        String output = console("20\n2\n1\n1\n" + patientIndex
                + "\n2\n1\n1\nReason\n2\n1\nObserved\nDiagnosed\nTreatment\n\nNotes\n3\n1\nReview soon\n4\n1\n0\n");
        assertFalse(output.contains("Error:"), output);
        assertEquals(1, reopen().referralMapper.findAll().size());
        assertEquals("Review soon", reopen().consultationMapper.forAppointment(appointment.getAppointmentID()).followUpRequirements());
    }

    @Test void consoleRestrictsClinicalActionsAndPatientAccess() {
        book(patient, slot);
        book(waiting, later);
        int patientIndex = m.patientMapper.findAll().indexOf(patient) + 1;
        String output = console("99\n20\n3\n" + patientIndex + "\n18\n5\n1\n0\n");
        assertTrue(output.contains("Enter a list number from 0 to 20."));
        assertTrue(output.contains("Enter a list number from 0 to 7."));
        String patientMenu = output.substring(output.indexOf("Current session: Patient"));
        assertTrue(patientMenu.contains("1. Book appointment"));
        assertTrue(patientMenu.contains("7. Switch role"));
        assertFalse(patientMenu.contains("Record consultation"));
        assertFalse(patientMenu.contains("View clinical record"));
        String details = output.substring(output.lastIndexOf("Patient — choose"));
        assertTrue(details.contains(patient.getFirstName() + " " + patient.getLastName()));
        assertFalse(details.contains(waiting.getFirstName() + " " + waiting.getLastName()));
        assertTrue(m.referralMapper.findAll().isEmpty());
    }

    @Test void consoleCancellationRescheduleAndWaitlistActionsPersist() {
        Appointment a = book(patient, slot);
        String output = console("10\n1\n1\n9\n1\n0\n");
        assertFalse(output.contains("Error:"), output);
        Appointment loaded = reopen().appointmentMapper.find(a.getAppointmentID());
        assertEquals("cancelled", loaded.getStatus());
        assertEquals(later.getAvailabilityID(), loaded.getSlot().getAvailabilityID());
        assertTrue(output.contains("Eligible waitlisted patients: 0"));
    }

    @Test void registrationCreatesClinicalRecordAndInvalidRegistrationLeavesNoRecords() {
        var controller = new RegisterPatientController(m.patientMapper);
        Patient registered = controller.registerPatient(Map.of("firstName", "New", "lastName", "Patient",
                "dateOfBirth", "1990-01-01", "phoneNumber", "123456"), null);
        assertEquals(registered, reopen().clinicalRecordMapper.findForPatient(registered.getPatientID()).patient());
        assertNotNull(registered.getClinicalRecord());
        assertEquals(registered.getClinicalRecord().recordID(), reopen().patientMapper.find(registered.getPatientID()).getClinicalRecord().recordID());
        int count = m.patientMapper.findAll().size();
        assertThrows(IllegalArgumentException.class, () -> controller.registerPatient(Map.of("firstName", "Bad", "lastName", "Patient",
                "dateOfBirth", "1990-01-01", "phoneNumber", "bad"), null));
        assertEquals(count, reopen().patientMapper.findAll().size());
    }

    @Test void unapprovedReferralCannotBeUsedForBooking() {
        Referral referral = m.referralMapper.newReferral(patient, other, "normal", "Reason", professional, null);
        referral.setStatus("rejected");
        assertThrows(IllegalArgumentException.class, () -> m.appointmentMapper.newAppointment(patient, professional, clinic,
                m.medicalServiceMapper.find("MS2"), slot, referral));
        assertTrue(reopen().appointmentMapper.findAll().isEmpty());
    }
}
