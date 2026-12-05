
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Persists resources and manages service requirements, availability and appointment reservations. */
public final class ResourceMapper extends AbstractMapper<Resource> {
    ResourceMapper(MapperContext context) { super(context); }

    /**
     * Finds a resource by its identifier.
     * @param id resource identifier
     * @return matching resource, or null if not found
     */
    public Resource find(String id) { return loadOne("SELECT * FROM Resource WHERE resourceID=?", id); }

    /**
     * Creates a resource with a unique name.
     * @param name resource name
     * @param type resource type
     * @return newly created resource
     * @throws IllegalArgumentException if the resource is invalid or its name already exists
     */
    public Resource create(String name, String type) {
        Resource resource = new Resource(id("RE"), name, type);
        int inserted = execute("INSERT INTO Resource VALUES (?, ?, ?) ON CONFLICT(resourceName) DO NOTHING",
                resource.resourceID(), resource.resourceName(), resource.resourceType());
        if (inserted == 0) throw new IllegalArgumentException("A resource with this name already exists.");
        return resource;
    }

    /**
     * Retrieves all resources ordered by name.
     * @return list of stored resources
     */
    public List<Resource> findAll() { return loadMany("SELECT * FROM Resource ORDER BY resourceName"); }

    /**
     * Retrieves the resources required by a medical service.
     * @param service medical service
     * @return required resources
     */
    public List<Resource> forService(MedicalService service) {
        return loadMany("SELECT r.* FROM Resource r JOIN Service_Resource s ON s.resourceID=r.resourceID WHERE s.serviceID=?", service.getServiceID());
    }

    /**
     * Associates a required resource with a medical service.
     * @param service medical service
     * @param resource required resource
     * @throws IllegalArgumentException if the service already has confirmed appointments and the requirement is new
     */
    public void requireForService(MedicalService service, Resource resource) {
        if (forService(service).contains(resource)) return;

        // Prevent new requirements from invalidating existing confirmed bookings.
        if (context.appointmentMapper.findAll().stream().anyMatch(a -> a.isConfirmed() && a.getService().equals(service)))
            throw new IllegalArgumentException("Configure resources before booking this service.");
        execute("INSERT INTO Service_Resource VALUES (?, ?)", service.getServiceID(), resource.resourceID());
    }

    /**
     * Adds an availability interval for a resource unless an identical interval exists.
     * @param resource available resource
     * @param date availability date
     * @param start interval start time
     * @param end interval end time
     * @throws IllegalArgumentException if the interval is invalid or overlaps existing availability
     */
    public void addAvailability(Resource resource, LocalDate date, LocalTime start, LocalTime end) {
        Checks.required(date, "Date");
        Checks.interval(start, end);
        boolean duplicate = context.availabilityMapper.findAll().stream().anyMatch(a -> resource.equals(a.getResource())
                && a.getDate().equals(date) && a.getStartTime().equals(start) && a.getEndTime().equals(end));
        if (!duplicate) context.availabilityMapper.addAll(List.of(new Availability(id("AV"), null, resource, date, start, end)));
    }

    /**
     * Checks whether a resource has a confirmed reservation overlapping the slot.
     * @param slot resource availability interval
     * @return whether an active reservation overlaps the interval
     */
    boolean hasReservationDuring(Availability slot) {
        return sql(db -> {
            try (ResultSet rows = findRow(db, "SELECT appointmentID FROM Appointment_Resource WHERE resourceID=?", slot.getResource().resourceID())) {
                while (rows.next()) {
                    Appointment a = context.appointmentMapper.find(rows.getString("appointmentID"));
                    if (a.isConfirmed() && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime())) return true;
                }
                return false;
            }
        });
    }

    /**
     * Validates resource availability and reservation conflicts for an appointment.
     * @param service requested medical service
     * @param slot requested appointment slot
     * @param exceptAppointmentID appointment excluded during rescheduling, or null
     * @throws IllegalArgumentException if a required resource is unavailable or already reserved
     */
    void validate(MedicalService service, Availability slot, String exceptAppointmentID) {
        for (Resource resource : forService(service)) {
            // Every required resource must be available for the entire appointment interval.
            boolean available = sql(db -> {
                try (ResultSet rows = findRow(db, "SELECT startTime, endTime FROM Availability WHERE resourceID=? AND date=?",
                        resource.resourceID(), slot.getDate().toString())) {
                    while (rows.next()) {
                        if (!slot.getStartTime().isBefore(LocalTime.parse(rows.getString("startTime")))
                                && !slot.getEndTime().isAfter(LocalTime.parse(rows.getString("endTime")))) return true;
                    }
                    return false;
                }
            });
            if (!available) throw new IllegalArgumentException("Resource unavailable: " + resource.resourceName());
            List<String> reservations = sql(db -> {
                var ids = new java.util.ArrayList<String>();
                try (ResultSet rows = findRow(db, "SELECT appointmentID FROM Appointment_Resource WHERE resourceID=?", resource.resourceID())) {
                    while (rows.next()) ids.add(rows.getString("appointmentID"));
                }
                return ids;
            });
            for (String id : reservations) {
                // Ignore the appointment's own reservation when rescheduling.
                if (id.equals(exceptAppointmentID)) continue;
                Appointment a = context.appointmentMapper.find(id);

                // Cancelled appointments do not block resource availability.
                if (a.isConfirmed() && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()))
                    throw new IllegalArgumentException("Resource already reserved: " + resource.resourceName());
            }
        }
    }

    /**
     * Creates reservation associations for all resources required by an appointment.
     * @param appointment appointment whose resources have been validated
     */
    void reserve(Appointment appointment) {
        for (Resource resource : forService(appointment.getService()))
            execute("INSERT INTO Appointment_Resource VALUES (?, ?)", appointment.getAppointmentID(), resource.resourceID());
    }


    @Override protected Resource doLoad(ResultSet row) throws SQLException {
        return new Resource(row.getString("resourceID"), row.getString("resourceName"), row.getString("resourceType"));
    }
}
