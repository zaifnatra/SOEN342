
import java.sql.ResultSet;
import java.sql.SQLException;

/** Persists professional schedules and their associations with clinic locations. */
public final class ProfessionalScheduleMapper extends AbstractMapper<ProfessionalSchedule> {
    ProfessionalScheduleMapper(MapperContext context) { super(context); }

    /**
     * Finds the schedule associated with a professional and clinic location.
     * @param professionalID professional identifier
     * @param clinicID clinic location identifier
     * @return matching schedule, or null if not found
     */
    public ProfessionalSchedule find(String professionalID, String clinicID) {
        return loadOne("SELECT * FROM Professional_Schedule WHERE professionalID = ? AND locationID = ?", professionalID, clinicID);
    }

    /**
     * Retrieves an existing schedule or creates one for the professional and clinic.
     * @param professional healthcare professional
     * @param clinic clinic location
     * @return existing or newly created schedule
     */
    public ProfessionalSchedule findOrCreate(HealthcareProfessional professional, ClinicLocation clinic) {
        // Reuse the schedule for an existing professional-clinic association.
        ProfessionalSchedule found = find(professional.getProfessionalID(), clinic.getLocationID());
        if (found != null) return found;
        String id = id("SCH");
        execute("INSERT INTO Professional_Schedule VALUES (?, ?, ?)", id, professional.getProfessionalID(), clinic.getLocationID());
        return loadOne("SELECT * FROM Professional_Schedule WHERE scheduleID = ?", id);
    }

    @Override protected ProfessionalSchedule doLoad(ResultSet r) throws SQLException {
        String id = r.getString("scheduleID");

        // Reuse loaded schedule objects through the Identity Map.
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new ProfessionalSchedule(id, context.healthcareProfessionalMapper.find(r.getString("professionalID")), context.clinicLocationMapper.find(r.getString("locationID"))); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading schedule", e); }
        });
    }
}
