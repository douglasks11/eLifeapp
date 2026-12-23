package br.com.elife.repository.support;

import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Acesso JDBC sobre Agroal (sem JPA), no mesmo padrão do QuebradaNews.
 * Chamadas bloqueantes: os controllers rodam em virtual threads.
 */
@ApplicationScoped
@Slf4j
public class JdbcRunner {

    private final AgroalDataSource dataSource;

    @Inject
    public JdbcRunner(AgroalDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    public <T> T queryOne(String sql, Object[] params, RowMapper<T> mapper) {
        try (Connection c = dataSource.getConnection()) {
            return queryOneOn(c, sql, params, mapper);
        } catch (SQLException e) {
            throw new JdbcException("queryOne failed: " + sql, e);
        }
    }

    public <T> List<T> queryList(String sql, Object[] params, RowMapper<T> mapper) {
        try (Connection c = dataSource.getConnection()) {
            return queryListOn(c, sql, params, mapper);
        } catch (SQLException e) {
            throw new JdbcException("queryList failed: " + sql, e);
        }
    }

    public int update(String sql, Object[] params) {
        try (Connection c = dataSource.getConnection()) {
            return updateOn(c, sql, params);
        } catch (SQLException e) {
            throw new JdbcException("update failed: " + sql, e);
        }
    }

    public <T> T queryOneOn(Connection c, String sql, Object[] params, RowMapper<T> mapper) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper.map(rs) : null;
            }
        } catch (SQLException e) {
            throw new JdbcException("queryOneOn failed: " + sql, e);
        }
    }

    public <T> List<T> queryListOn(Connection c, String sql, Object[] params, RowMapper<T> mapper) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new JdbcException("queryListOn failed: " + sql, e);
        }
    }

    public int updateOn(Connection c, String sql, Object[] params) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new JdbcException("updateOn failed: " + sql, e);
        }
    }

    /** Executa o trabalho numa transação: commit no fim, rollback em qualquer exceção. */
    public <T> T inTransaction(Function<Connection, T> work) {
        try (Connection c = dataSource.getConnection()) {
            boolean original = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                T result = work.apply(c);
                c.commit();
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(c);
                throw e;
            } finally {
                c.setAutoCommit(original);
            }
        } catch (SQLException e) {
            throw new JdbcException("transaction failed", e);
        }
    }

    private void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ex) {
            log.warn("[JDBC] rollback failed: {}", ex.getMessage());
        }
    }

    public static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        if (params == null) return;
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p instanceof LocalDateTime ldt) {
                ps.setTimestamp(idx, Timestamp.valueOf(ldt));
            } else if (p instanceof String[] arr) {
                ps.setArray(idx, ps.getConnection().createArrayOf("text", arr));
            } else if (p instanceof Integer[] arr) {
                ps.setArray(idx, ps.getConnection().createArrayOf("integer", arr));
            } else {
                // UUID, String, números, boolean, LocalDate, LocalTime, OffsetDateTime: o driver resolve.
                ps.setObject(idx, p);
            }
        }
    }

    public static class JdbcException extends RuntimeException {
        public JdbcException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
