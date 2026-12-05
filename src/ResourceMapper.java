import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ResourceMapper extends AbstractMapper<Resource> {
    ResourceMapper(MapperContext context) { super(context); }

    public Resource find(String id) { return loadOne("SELECT * FROM Resource WHERE resourceID=?", id); }

    public Resource create(String name, String type) {
        Resource resource = new Resource(id("RE"), name, type);
        int inserted = execute("INSERT INTO Resource VALUES (?, ?, ?) ON CONFLICT(resourceName) DO NOTHING",
                resource.resourceID(), resource.resourceName(), resource.resourceType());
        if (inserted == 0) throw new IllegalArgumentException("A resource with this name already exists.");
        return resource;
    }

    public List<Resource> findAll() { return loadMany("SELECT * FROM Resource ORDER BY resourceName"); }

    public List<Resource> forService(MedicalService service) {
        return loadMany("SELECT r.* FROM Resource r JOIN Service_Resource s ON s.resourceID=r.resourceID WHERE s.serviceID=?", service.getServiceID());
    }

    public void requireForService(MedicalService service, Resource resource) {
        if (forService(service).contains(resource)) return;
        if (context.appointmentMapper.findAll().stream().anyMatch(a -> a.isConfirmed() && a.getService().equals(service)))
            throw new IllegalArgumentException("Configure resources before booking this service.");
        execute("INSERT INTO Service_Resource VALUES (?, ?)", service.getServiceID(), resource.resourceID());
    }

    public void addAvailability(Resource resource, LocalDate date, LocalTime start, LocalTime end) {
        Checks.required(date, "Date");
        Checks.interval(start, end);
        boolean duplicate = context.availabilityMapper.findAll().stream().anyMatch(a -> resource.equals(a.getResource())
                && a.getDate().equals(date) && a.getStartTime().equals(start) && a.getEndTime().equals(end));
        if (!duplicate) context.availabilityMapper.addAll(List.of(new Availability(id("AV"), null, resource, date, start, end)));
    }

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

    void validate(MedicalService service, Availability slot, String exceptAppointmentID) {
        for (Resource resource : forService(service)) {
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
                if (id.equals(exceptAppointmentID)) continue;
                Appointment a = context.appointmentMapper.find(id);
                if (a.isConfirmed() && a.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()))
                    throw new IllegalArgumentException("Resource already reserved: " + resource.resourceName());
            }
        }
    }

    void reserve(Appointment appointment) {
        for (Resource resource : forService(appointment.getService()))
            execute("INSERT INTO Appointment_Resource VALUES (?, ?)", appointment.getAppointmentID(), resource.resourceID());
    }

    @Override protected Resource doLoad(ResultSet row) throws SQLException {
        return new Resource(row.getString("resourceID"), row.getString("resourceName"), row.getString("resourceType"));
    }
}
