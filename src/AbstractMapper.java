
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides shared JDBC operations and a per-mapper Identity Map.
 * Concrete mappers extend this class to persist and reconstruct domain objects.
 *
 * @param <T> type of domain object managed by the mapper
 */
public abstract class AbstractMapper<T> {
    protected final MapperContext context;
    protected final DatabaseConnection connection;

    /** Stores previously loaded domain objects by their persistent identifiers. */
    protected final Map<String, T> loadedObjects = new HashMap<>();

    /**
     * Initializes the mapper with its shared persistence context.
     * @param context shared mapper context
     */
    protected AbstractMapper(MapperContext context) {
        this.context = context;
        this.connection = context == null ? null : context.connection;
    }

    /**
     * Represents a database operation that may throw a SQL exception.
     * @param <R> operation result type
     */
    @FunctionalInterface protected interface SqlWork<R> { R apply(Connection connection) throws SQLException; }

    /**
     * Executes a database operation through the shared database connection.
     * @param <R> operation result type
     * @param work database operation to execute
     * @return result of the operation
     */
    protected <R> R sql(SqlWork<R> work) {
        return connection.read(work::apply);
    }

    /**
     * Executes a parameterized SQL modification statement.
     * @param query SQL statement
     * @param args statement parameters
     * @return number of affected rows
     */
    protected int execute(String query, Object... args) {
        return sql(db -> {
            try (PreparedStatement ps = db.prepareStatement(query)) {
                bind(ps, args);
                return ps.executeUpdate();
            }
        });
    }

    /**
     * Executes a parameterized SQL query.
     * The caller is responsible for closing the returned result set.
     * @param db active database connection
     * @param query SQL query
     * @param args query parameters
     * @return result set containing matching rows
     * @throws SQLException if the database operation fails
     */
    protected ResultSet findRow(Connection db, String query, Object... args) throws SQLException {
        PreparedStatement ps = db.prepareStatement(query);
        bind(ps, args);
        return ps.executeQuery();
    }

    /**
     * Binds supplied arguments to a prepared statement.
     * @param ps prepared statement
     * @param args parameter values in query order
     * @throws SQLException if parameter binding fails
     */
    protected void bind(PreparedStatement ps, Object... args) throws SQLException {
        // JDBC parameter positions start at 1 rather than 0.
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    /**
     * Loads the first matching database row as a domain object.
     * @param query SQL query
     * @param args query parameters
     * @return reconstructed domain object, or null if no row matches
     */
    protected T loadOne(String query, Object... args) {
        return sql(db -> {
            try (ResultSet row = findRow(db, query, args)) { return row.next() ? doLoad(row) : null; }
        });
    }

    /**
     * Loads all matching database rows as domain objects.
     * @param query SQL query
     * @param args query parameters
     * @return unmodifiable list of reconstructed domain objects
     */
    protected List<T> loadMany(String query, Object... args) {
        return sql(db -> {
            List<T> result = new ArrayList<>();
            try (ResultSet rows = findRow(db, query, args)) { while (rows.next()) result.add(doLoad(rows)); }
            return List.copyOf(result);
        });
    }

    /** Clears cached domain objects to prevent reuse of stale persistent state. */
    void clearCache() { loadedObjects.clear(); }

    /**
     * Generates a persistent identifier using a domain-specific prefix and UUID.
     * @param prefix identifier prefix
     * @return generated identifier
     */
    protected String id(String prefix) { 
        return prefix + "-" + java.util.UUID.randomUUID(); 
    }

    /**
     * Reconstructs a domain object from the current database row.
     * Concrete mappers provide their own mapping implementation.
     * @param row database result set positioned at the current row
     * @return reconstructed domain object
     * @throws SQLException if reading the row fails
     */
    protected abstract T doLoad(ResultSet row) throws SQLException;
}
