package com.bloodlink.dao;

import com.bloodlink.db.DataAccessException;
import com.bloodlink.db.Database;
import com.bloodlink.model.Entity;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JDBC plumbing shared by all DAOs (template-method pattern: subclasses supply mapRow). */
public abstract class BaseDao<T extends Entity> implements CrudDao<T> {

    protected abstract T mapRow(ResultSet rs) throws SQLException;

    protected List<T> query(String sql, Object... params) {
        return queryList(sql, this::mapRow, params);
    }

    protected Optional<T> queryOne(String sql, Object... params) {
        List<T> list = query(sql, params);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    protected <R> List<R> queryList(String sql, RowMapper<R> mapper, Object... params) {
        return Database.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                bind(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    List<R> rows = new ArrayList<>();
                    while (rs.next()) {
                        rows.add(mapper.map(rs));
                    }
                    return rows;
                }
            }
        });
    }

    protected int queryInt(String sql, Object... params) {
        List<Integer> values = queryList(sql, rs -> rs.getInt(1), params);
        return values.isEmpty() ? 0 : values.get(0);
    }

    /** Runs a "SELECT label, COUNT(*)" style query into an ordered map. */
    protected Map<String, Integer> queryCounts(String sql, Object... params) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        queryList(sql, rs -> {
            counts.put(rs.getString(1), rs.getInt(2));
            return null;
        }, params);
        return counts;
    }

    protected int executeUpdate(String sql, Object... params) {
        return Database.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                bind(ps, params);
                return ps.executeUpdate();
            }
        });
    }

    /** Executes an INSERT and returns the generated primary key. */
    protected int insert(String sql, Object... params) {
        return Database.withConnection(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(ps, params);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
                throw new DataAccessException("Insert did not return a generated key");
            }
        });
    }

    protected void requireRowsAffected(int rows, String what) {
        if (rows == 0) {
            throw new DataAccessException(what + " no longer exists (it may have been deleted by another user).");
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int index = i + 1;
            if (p == null) {
                ps.setNull(index, Types.NULL);
            } else if (p instanceof LocalDate d) {
                ps.setDate(index, Date.valueOf(d));
            } else if (p instanceof LocalDateTime dt) {
                ps.setTimestamp(index, Timestamp.valueOf(dt));
            } else if (p instanceof Enum<?> e) {
                ps.setString(index, e.name());
            } else if (p instanceof Boolean b) {
                ps.setBoolean(index, b);
            } else {
                ps.setObject(index, p);
            }
        }
    }

    // ---- ResultSet helpers -------------------------------------------------------------

    protected static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }

    protected static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }

    protected static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int v = rs.getInt(column);
        return rs.wasNull() ? null : v;
    }

    protected static <E extends Enum<E>> E getEnum(ResultSet rs, String column, Class<E> type) throws SQLException {
        String v = rs.getString(column);
        return v == null ? null : Enum.valueOf(type, v);
    }
}
