import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AvailabilityMapper extends AbstractMapper<Availability> {
    AvailabilityMapper(MapperContext context) { super(context); }

    public void addAll(List<Availability> slots) {
        List<Availability> checked = new ArrayList<>(findAll());
        for (Availability slot : slots) {
            Checks.required(slot, "Availability");
            for (Availability existing : checked) if (existing.getSchedule().getProfessional().equals(slot.getSchedule().getProfessional())
                    && existing.overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime()))
                throw new IllegalArgumentException("Overlapping professional availability, including across clinics: " + slot);
            checked.add(slot);
        }
        sql(db -> {
            boolean prior = db.getAutoCommit(); db.setAutoCommit(false);
            try (var ps = db.prepareStatement("INSERT INTO Availability VALUES (?, ?, ?, ?, ?)")) {
                for (Availability slot : slots) {
                    ps.setString(1, slot.getAvailabilityID()); ps.setString(2, slot.getSchedule().getScheduleID());
                    ps.setString(3, slot.getDate().toString()); ps.setString(4, slot.getStartTime().toString()); ps.setString(5, slot.getEndTime().toString()); ps.addBatch();
                }
                ps.executeBatch(); db.commit(); db.setAutoCommit(prior);
                for (Availability slot : slots) slot.getSchedule().addAvailability(slot);
                return null;
            } catch (SQLException | RuntimeException e) { db.rollback(); throw e; }
        });
    }

    public List<Availability> findAvailable(String professionalID, String clinicID, LocalDateTime from, LocalDateTime to) {
        if (!from.isBefore(to)) throw new IllegalArgumentException("Search start must be before search end.");
        return findAll().stream().filter(s -> professionalID == null || s.getSchedule().getProfessional().getProfessionalID().equals(professionalID))
                .filter(s -> clinicID == null || s.getSchedule().getClinic().getLocationID().equals(clinicID))
                .filter(s -> !s.getStart().isBefore(from) && !s.getEnd().isAfter(to))
                .filter(s -> !context.appointmentMapper.hasConflict(s.getSchedule().getProfessional().getProfessionalID(), s.getDate(), s.getStartTime(), s.getEndTime())).toList();
    }
    
    public List<Availability> findAll() { 
        return loadMany("SELECT * FROM Availability ORDER BY date, startTime").stream().sorted(Comparator.comparing(Availability::getStart).thenComparing(s -> s.getSchedule().getProfessional().getName())).toList(); 
    }
    
    @Override protected Availability doLoad(ResultSet r) throws SQLException {
        String id = r.getString("availabilityID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try {
                ProfessionalSchedule schedule = context.professionalScheduleMapper.loadOne("SELECT * FROM Professional_Schedule WHERE scheduleID = ?", r.getString("scheduleID"));
                Availability slot = new Availability(id, schedule, LocalDate.parse(r.getString("date")), LocalTime.parse(r.getString("startTime")), LocalTime.parse(r.getString("endTime")));
                schedule.addAvailability(slot);
                return slot;
            }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading availability", e); }
        });
    }
}
