package edu.proyecto.texto.persistence;

import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.domain.ExecutionRecord;
import edu.proyecto.texto.domain.ExecutionRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación JDBC (H2) del puerto {@link ExecutionRepository}: CRUD completo con
 * {@link PreparedStatement} (sin concatenar SQL) y try-with-resources.
 */
public final class JdbcExecutionRepository implements ExecutionRepository {

    private static final int MAX_TEXT = 500;
    private static final String COLUMNS =
            "id, strategy_id, processing_mode, text_length, elapsed_ms, ok, reason, error, created_at";

    private final DbConfig config;

    /** Abre el repositorio y crea el esquema si no existe. */
    public JdbcExecutionRepository(DbConfig config) {
        this.config = config;
        initSchema();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(config.url(), config.user(), config.password());
    }

    private void initSchema() {
        String script = readSchema();
        try (Connection c = connect(); Statement st = c.createStatement()) {
            for (String sql : script.split(";")) {
                String cleaned = stripComments(sql).strip();
                if (!cleaned.isEmpty()) st.execute(cleaned);
            }
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo crear el esquema", e);
        }
    }

    private static String readSchema() {
        try (InputStream in = JdbcExecutionRepository.class.getClassLoader().getResourceAsStream("db/schema.sql")) {
            if (in == null) throw new PersistenceException("Falta el recurso db/schema.sql");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenceException("No se pudo leer db/schema.sql", e);
        }
    }

    private static String stripComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (!line.strip().startsWith("--")) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private static String cut(String s) {
        return s == null || s.length() <= MAX_TEXT ? s : s.substring(0, MAX_TEXT);
    }

    // ---------------------------------------------------------------- CREATE
    @Override
    public ExecutionRecord save(ExecutionRecord r) {
        String sql = "INSERT INTO executions (strategy_id, processing_mode, text_length, elapsed_ms, ok, reason, error, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, r);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new PersistenceException("La base no devolvió el id generado");
                return r.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo guardar la ejecución", e);
        }
    }

    private static void bind(PreparedStatement ps, ExecutionRecord r) throws SQLException {
        ps.setString(1, r.strategyId());
        ps.setString(2, r.mode().name());
        ps.setInt(3, r.textLength());
        ps.setDouble(4, r.elapsedMs());
        ps.setBoolean(5, r.ok());
        ps.setString(6, cut(r.reason()));
        ps.setString(7, cut(r.error()));
        ps.setTimestamp(8, Timestamp.from(r.createdAt()));
    }

    // ------------------------------------------------------------------ READ
    @Override
    public Optional<ExecutionRecord> findById(long id) {
        List<ExecutionRecord> rows = query("SELECT " + COLUMNS + " FROM executions WHERE id = ?", ps -> ps.setLong(1, id));
        return rows.stream().findFirst();
    }

    @Override
    public List<ExecutionRecord> findAll() {
        return query("SELECT " + COLUMNS + " FROM executions ORDER BY id ASC", ps -> { });
    }

    @Override
    public List<ExecutionRecord> findRecent(int limit) {
        if (limit <= 0) return List.of();
        List<ExecutionRecord> newestFirst = new ArrayList<>(query(
                "SELECT " + COLUMNS + " FROM executions ORDER BY id DESC LIMIT ?", ps -> ps.setInt(1, limit)));
        Collections.reverse(newestFirst);
        return newestFirst;
    }

    @Override
    public List<ExecutionRecord> findByStrategy(String strategyId) {
        return query("SELECT " + COLUMNS + " FROM executions WHERE strategy_id = ? ORDER BY id ASC",
                ps -> ps.setString(1, strategyId));
    }

    @Override
    public Map<String, Long> countByStrategy() {
        String sql = "SELECT strategy_id, COUNT(*) FROM executions GROUP BY strategy_id ORDER BY strategy_id";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) counts.put(rs.getString(1), rs.getLong(2));
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo contar por componente", e);
        }
        return counts;
    }

    // ---------------------------------------------------------------- UPDATE
    @Override
    public boolean update(ExecutionRecord r) {
        if (r.id() == null) throw new IllegalArgumentException("No se puede actualizar un registro sin id");
        String sql = "UPDATE executions SET strategy_id = ?, processing_mode = ?, text_length = ?, elapsed_ms = ?, "
                + "ok = ?, reason = ?, error = ?, created_at = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, r);
            ps.setLong(9, r.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo actualizar la ejecución " + r.id(), e);
        }
    }

    // ---------------------------------------------------------------- DELETE
    @Override
    public boolean delete(long id) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM executions WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo borrar la ejecución " + id, e);
        }
    }

    @Override
    public int deleteAll() {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM executions")) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo vaciar la tabla", e);
        }
    }

    // --------------------------------------------------------------- helpers
    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<ExecutionRecord> query(String sql, Binder binder) {
        List<ExecutionRecord> rows = new ArrayList<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rows.add(map(rs));
            }
        } catch (SQLException e) {
            throw new PersistenceException("Error consultando ejecuciones", e);
        }
        return rows;
    }

    private static ExecutionRecord map(ResultSet rs) throws SQLException {
        return new ExecutionRecord(
                rs.getLong("id"),
                rs.getString("strategy_id"),
                ProcessingMode.valueOf(rs.getString("processing_mode")),
                rs.getInt("text_length"),
                rs.getDouble("elapsed_ms"),
                rs.getBoolean("ok"),
                rs.getString("reason"),
                rs.getString("error"),
                rs.getTimestamp("created_at").toInstant());
    }
}
