
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Represents an appointment between a patient and a healthcare professional
 * at a specific clinic, for a medical service and availability slot.
 * Validates booking relationships and referral requirements.
 */
public final class Appointment {
    // Booking relationships are read-only; changes must go through conflict and referral checks.
    private final String appointmentID;
    private final Patient patient;
    private final HealthcareProfessional professional;
    private final ClinicLocation clinic;
    private final MedicalService service;
    private final Availability slot;
    private final Referral referral;
    private String status = "confirmed";

    /**
     * Creates a confirmed appointment after validating its booking relationships
     * and referral requirements.
     *
     * @param appointmentID unique appointment identifier
     * @param patient patient receiving care
     * @param professional treating healthcare professional
     * @param clinic clinic where the appointment takes place
     * @param service requested medical service
     * @param slot selected availability slot
     * @param referral associated referral, or null when not required
     * @throws IllegalArgumentException if required information is invalid,
     *         the slot does not match the professional and clinic,
     *         or referral requirements are not satisfied
     */
    public Appointment(String appointmentID, Patient patient, HealthcareProfessional professional,
                       ClinicLocation clinic, MedicalService service, Availability slot, Referral referral) {
        this.appointmentID = Checks.text(appointmentID, "Appointment ID");
        this.patient = Checks.required(patient, "Patient");
        this.professional = Checks.required(professional, "Professional");
        this.clinic = Checks.required(clinic, "Clinic");
        this.service = Checks.required(service, "Service");
        this.slot = Checks.required(slot, "Slot");
        this.referral = referral;

        // Ensure the selected slot belongs to the requested professional and clinic.
        if (slot.getSchedule() == null || !slot.getSchedule().getProfessional().equals(professional)
                || !slot.getSchedule().getClinic().equals(clinic)) {
            throw new IllegalArgumentException("The slot does not belong to that professional and clinic.");
        }

        // Validate mandatory referrals and any optional referral supplied.
        if ((service.isReferralRequired() && referral == null)
                || (referral != null && !referral.isValidFor(patient, professional, service))) {
            throw new IllegalArgumentException("A valid referral for this patient and professional/specialty is required.");
        }
    }

    /** @return unique appointment identifier */
    public String getAppointmentID() {
        return appointmentID;
    }

    /** @return patient associated with the appointment */
    public Patient getPatient() {
        return patient;
    }

    /** @return healthcare professional assigned to the appointment */
    public HealthcareProfessional getProfessional() {
        return professional;
    }

    /** @return clinic where the appointment takes place */
    public ClinicLocation getClinic() {
        return clinic;
    }

    /** @return requested medical service */
    public MedicalService getService() {
        return service;
    }

    /** @return availability slot associated with the appointment */
    public Availability getSlot() {
        return slot;
    }

    /** @return associated referral, or null if none was supplied */
    public Referral getReferral() {
        return referral;
    }

    // Equality uses stable identity, including when descriptive fields are edited.
    /**
     * Compares appointments using their persistent identifiers.
     * @param other object to compare
     * @return true if both objects represent the same appointment
     */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof Appointment that && appointmentID.equals(that.appointmentID);
    }

    /**
     * Returns a hash code based on the appointment identifier.
     * @return appointment identity hash code
     */
    @Override
    public int hashCode() {
        return appointmentID.hashCode();
    }

    /** @return current appointment status */
    public String getStatus() {
        return status;
    }

    /**
     * Checks whether the appointment is currently confirmed.
     * @return true if the appointment is confirmed
     */
    public boolean isConfirmed() {
        return "confirmed".equals(status);
    }

    // Keep the booking and its identity for history; cancelling again has no additional effect.
    /**
     * Changes the appointment object's status to cancelled.
     * This operation does not directly update persistent storage.
     */
    public void cancel() {
        status = "cancelled";
    }

    /**
     * Checks whether the appointment's availability slot overlaps
     * the supplied date and time interval.
     *
     * @param date date of the interval
     * @param startTime interval start time
     * @param endTime interval end time
     * @return true if the intervals overlap
     */
    public boolean overlaps(LocalDate date, LocalTime startTime, LocalTime endTime) {
        return slot.overlaps(date, startTime, endTime);
    }

    /**
     * Returns a readable appointment summary for display.
     * @return appointment identifier, patient name, slot, service and status
     */
    @Override
    public String toString() {
        return appointmentID + " | " + patient.getFirstName() + " " + patient.getLastName() + " | " + slot
                + " | " + service.getServiceName() + " | " + getStatus();
    }
}
