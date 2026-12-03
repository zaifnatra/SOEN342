import java.sql.ResultSet;
import java.sql.SQLException;

public final class ProfessionalScheduleMapper extends AbstractMapper<ProfessionalSchedule> {
    ProfessionalScheduleMapper(MapperContext context) { super(context); }

    public ProfessionalSchedule find(String professionalID, String clinicID) {
        return loadOne("SELECT * FROM Professional_Schedule WHERE professionalID = ? AND locationID = ?", professionalID, clinicID);
    }

    public ProfessionalSchedule findOrCreate(HealthcareProfessional professional, ClinicLocation clinic) {
        ProfessionalSchedule found = find(professional.getProfessionalID(), clinic.getLocationID());
        if (found != null) return found;
        String id = id("SCH");
        execute("INSERT INTO Professional_Schedule VALUES (?, ?, ?)", id, professional.getProfessionalID(), clinic.getLocationID());
        return loadOne("SELECT * FROM Professional_Schedule WHERE scheduleID = ?", id);
    }
    
    @Override protected ProfessionalSchedule doLoad(ResultSet r) throws SQLException {
        String id = r.getString("scheduleID");
        return loadedObjects.computeIfAbsent(id, key -> {
            try { return new ProfessionalSchedule(id, context.healthcareProfessionalMapper.find(r.getString("professionalID")), context.clinicLocationMapper.find(r.getString("locationID"))); }
            catch (SQLException e) { throw DatabaseConnection.persistenceError("loading schedule", e); }
        });
    }
}
