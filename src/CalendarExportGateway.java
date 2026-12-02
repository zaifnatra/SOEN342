import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion;

/** Adapts domain appointments to iCal4j without exposing the library to the controller. */
public final class CalendarExportGateway {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("America/Montreal");

    /**
     * Writes a validated calendar with appointment times, professional details, and clinic location.
     * Patient identity, insurance, and clinical details are excluded from every export.
     *
     * @param appointments the appointments already selected by the controller
     * @param filePath destination file; an existing file is replaced after validation
     * @param includeProfessionalInTitle whether to name the treating professional in event titles
     * @throws IllegalArgumentException if no appointments were selected
     * @throws IOException if validation or writing fails
     */
    public void export(List<Appointment> appointments, Path filePath,
                       boolean includeProfessionalInTitle) throws IOException {
        if (appointments.isEmpty()) {
            throw new IllegalArgumentException("No appointments match the selected filters. No file was written.");
        }

        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//SOEN342//Appointment System//EN"));
        calendar.add(ImmutableVersion.VERSION_2_0);

        for (Appointment appointment : appointments) {
            Availability slot = appointment.getSlot();
            HealthcareProfessional professional = appointment.getProfessional();
            String professionalType = professional.getType() == ProfessionalType.FamilyPhysician
                    ? "Family physician" : professional.getType().name();
            // Use UTC instants so readers do not have to interpret floating local times.
            VEvent event = new VEvent(
                    slot.getDate().atTime(slot.getStartTime()).atZone(CLINIC_ZONE).toInstant(),
                    slot.getDate().atTime(slot.getEndTime()).atZone(CLINIC_ZONE).toInstant(),
                    includeProfessionalInTitle
                            ? "Appointment with " + professional.getTitle() + " " + professional.getName()
                            : "Appointment");
            // Use only professional/clinic information, never patient or referral text.
            event.add(new Description("Professional type: " + professionalType
                    + "\nSpecialty: " + professional.getSpeciality().getSpecialtyName()));
            event.add(new Location(appointment.getClinic().getAddress()));
            // Re-exporting the same appointment must preserve its identity.
            event.add(new Uid(appointment.getAppointmentID() + "@soen342"));
            calendar.add(event);
        }

        // CalendarOutputter logs validation errors; explicitly reject them before touching the destination.
        if (calendar.validate().hasErrors()) {
            throw new IOException("Could not generate a valid appointment calendar.");
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new CalendarOutputter().output(calendar, output);
        Files.write(filePath, output.toByteArray());
    }
}
