import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

/** Shared JDBC operations and per-mapper identity map. */
public abstract class AbstractMapper<T> {
    protected final MapperContext context;
    protected final DatabaseConnection connection;
    protected final Map<String, T> loadedObjects = new HashMap<>();

    protected AbstractMapper(MapperContext context) {
        this.context = context;
        this.connection = context == null ? null : context.connection;
    }

    @FunctionalInterface protected interface SqlWork<R> { R apply(Connection connection) throws SQLException; }
    protected <R> R sql(SqlWork<R> work) {
        try (Connection db = connection.getConnection()) { return work.apply(db); }
        catch (SQLException e) { throw DatabaseConnection.persistenceError("operation", e); }
    }

    protected int execute(String query, Object... args) {
        return sql(db -> {
            try (PreparedStatement ps = db.prepareStatement(query)) {
                bind(ps, args);
                return ps.executeUpdate();
            }
        });
    }

    protected ResultSet findRow(Connection db, String query, Object... args) throws SQLException {
        PreparedStatement ps = db.prepareStatement(query);
        bind(ps, args);
        return ps.executeQuery();
    }

    protected void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    protected T loadOne(String query, Object... args) {
        return sql(db -> {
            try (ResultSet row = findRow(db, query, args)) { return row.next() ? doLoad(row) : null; }
        });
    }

    protected List<T> loadMany(String query, Object... args) {
        return sql(db -> {
            List<T> result = new ArrayList<>();
            try (ResultSet rows = findRow(db, query, args)) { while (rows.next()) result.add(doLoad(rows)); }
            return List.copyOf(result);
        });
    }

    protected String id(String prefix) { 
        return prefix + "-" + java.util.UUID.randomUUID(); 
    }
    
    protected abstract T doLoad(ResultSet row) throws SQLException;
}
