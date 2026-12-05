
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Persists professional and resource availability and searches for unbooked professional slots. */
public final class AvailabilityMapper extends AbstractMapper<Availability> {
    AvailabilityMapper(MapperContext context) { super(context); }

    /**
     * Finds a stored record by its persistent identifier.
     * @param id persistent identifier
     * @return matching object, or null if not found
     */
    public Availability find(String id) { return loadOne("SELECT * FROM Availability WHERE availabilityID=?", id); }

    /**
     * Deletes availability that has no appointment history or active resource reservation.
     * @param id availability identifier
     * @throws IllegalArgumentException if the slot is missing or protected by appointment history or a reservation
     */
    public void remove(String id) {
        Availability slot = Checks.required(find(id), "Availability");
        if (slot.getResource() != null && context.resourceMapper.hasReservationDuring(slot))
            throw new IllegalArgumentException("Resource availability with an active reservation cannot be deleted.");

        // Preserve historical appointment references even after cancellation.
        if (context.appointmentMapper.findAll().stream().anyMatch(a -> a.getSlot().getAvailabilityID().equals(id)))
            throw new IllegalArgumentException("Availability with appointment history cannot be deleted.");
        execute("DELETE FROM Availability WHERE availabilityID=?", id);
        if (slot.getSchedule() != null) slot.getSchedule().removeAvailability(slot);
        loadedObjects.remove(id);
    }

    /**
     * Validates overlapping intervals and inserts availability slots as a batch.
     * @param slots slots to insert
     * @throws IllegalArgumentException if a slot is invalid or overlaps existing or submitted availability
     */
    public void addAll(List<Availability> slots) {
        List<Availability> checked = new ArrayList<>(findAll());
        for (Availability slot : slots) {
            Checks.required(slot, "Availability");
            for (Availability existing : checked) if (((existing.getResource() != null && existing.getResource().equals(slot.getResource()))
                    || (existing.getSchedule() != null && slot.getSchedule() != null
                    && existing.getSchedule().getProfessional().equals(slot.getSchedule().getProfessional())))
                    && existing.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()))
                throw new IllegalArgumentException("Overlapping availability, including across clinics: " + slot);

            // Include each accepted slot in subsequent overlap checks within this batch.
            checked.add(slot);
        }
        context.transaction(() -> sql(db -> {
            try (var ps = db.prepareStatement("INSERT INTO Availability VALUES (?, ?, ?, ?, ?, ?)")) {
                for (Availability slot : slots) {
                    ps.setString(1, slot.getAvailabilityID());
                    ps.setString(2, slot.getSchedule() == null ? null : slot.getSchedule().getScheduleID());
                    ps.setString(3, slot.getResource() == null ? null : slot.getResource().resourceID());
                    ps.setString(4, slot.getDate().toString()); ps.setString(5, slot.getStartTime().toString()); ps.setString(6, slot.getEndTime().toString()); ps.addBatch();
                }
                ps.executeBatch();
                for (Availability slot : slots) if (slot.getSchedule() != null) slot.getSchedule().addAvailability(slot);
                return null;
            }
        }));
    }

    /**
     * Finds professional slots fully within the requested interval without confirmed appointment conflicts.
     * @param professionalID professional identifier, or null for all
     * @param clinicID clinic identifier, or null for all
     * @param from earliest slot start
     * @param to latest slot end
     * @return matching unbooked slots
     * @throws IllegalArgumentException if the start is not before the end
     */
    public List<Availability> findAvailable(String professionalID, String clinicID, LocalDateTime from, LocalDateTime to) {
        if (!from.isBefore(to)) throw new IllegalArgumentException("Search start must be before search end.");
        return findProfessionalSlots().stream().filter(s -> professionalID == null || s.getSchedule().getProfessional().getProfessionalID().equals(professionalID))
                .filter(s -> clinicID == null || s.getSchedule().getClinic().getLocationID().equals(clinicID))
                .filter(s -> !s.getStart().isBefore(from) && !s.getEnd().isAfter(to))
                .filter(s -> !context.appointmentMapper.hasConflict(s.getSchedule().getProfessional().getProfessionalID(), s.getDate(), s.getStartTime(), s.getEndTime())).toList();
    }

    /**
     * Retrieves availability associated with professional schedules only.
     * @return professional availability slots
     */
    public List<Availability> findProfessionalSlots() { return findAll().stream().filter(s -> s.getSchedule() != null).toList(); }

    /**
     * Retrieves all stored records.
     * @return list of stored objects
     */
    public List<Availability> findAll() {
        return loadMany("SELECT * FROM Availability ORDER BY date, startTime").stream().sorted(Comparator.comparing(Availability::getStart).thenComparing(s -> s.getSchedule() == null ? s.getResource().resourceName() : s.getSchedule().getProfessional().getName())).toList();
    }


    @Override protected Availability doLoad(ResultSet r) throws SQLException {
        String id = r.getString("availabilityID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                ProfessionalSchedule schedule = context.professionalScheduleMapper.loadOne("SELECT * FROM Professional_Schedule WHERE scheduleID = ?", r.getString("scheduleID"));
                Resource resource = context.resourceMapper.find(r.getString("resourceID"));
                Availability slot = new Availability(id, schedule, resource, LocalDate.parse(r.getString("date")), LocalTime.parse(r.getString("startTime")), LocalTime.parse(r.getString("endTime")));
                if (schedule != null) schedule.addAvailability(slot);
                return slot;
            }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading availability", e); }
        });
    }
}
