package com.bloodlink.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Central JDBC access point (MySQL driver). Supplies connections and runs units of work,
 * optionally inside a transaction that is shared by every DAO call on the same thread.
 */
public final class Database {

    @FunctionalInterface
    public interface SqlWork<R> {
        R execute(Connection connection) throws SQLException;
    }

    private static final ThreadLocal<Connection> TRANSACTION = new ThreadLocal<>();
    private static String url;
    private static String user;
    private static String password;

    private Database() {
    }

    private static synchronized void loadConfig() {
        if (url != null) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new DataAccessException("Unable to read db.properties", e);
        }
        url = env("BLOODLINK_DB_URL", props.getProperty("db.url",
                "jdbc:mysql://localhost:3306/bloodlink?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"));
        user = env("BLOODLINK_DB_USER", props.getProperty("db.user", "bloodlink"));
        password = env("BLOODLINK_DB_PASSWORD", props.getProperty("db.password", "bloodlink"));
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    /** Opens a new physical connection (caller must close it). */
    public static Connection openConnection() throws SQLException {
        loadConfig();
        return DriverManager.getConnection(url, user, password);
    }

    public static String describeTarget() {
        loadConfig();
        return url + " (user " + user + ")";
    }

    /** Runs work on the current transaction's connection, or on a short-lived one. */
    public static <R> R withConnection(SqlWork<R> work) {
        Connection tx = TRANSACTION.get();
        try {
            if (tx != null) {
                return work.execute(tx);
            }
            try (Connection connection = openConnection()) {
                return work.execute(connection);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        }
    }

    /**
     * Runs work atomically. Nested calls join the outer transaction. Any exception rolls
     * back every statement executed through the DAOs on this thread.
     */
    public static <R> R inTransaction(SqlWork<R> work) {
        if (TRANSACTION.get() != null) {
            return withConnection(work);
        }
        Connection connection = null;
        try {
            connection = openConnection();
            connection.setAutoCommit(false);
            TRANSACTION.set(connection);
            R result = work.execute(connection);
            connection.commit();
            return result;
        } catch (SQLException e) {
            rollbackQuietly(connection);
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            rollbackQuietly(connection);
            throw e;
        } finally {
            TRANSACTION.remove();
            if (connection != null) {
                try {
                    connection.setAutoCommit(true);
                    connection.close();
                } catch (SQLException ignored) {
                    // connection already unusable
                }
            }
        }
    }

    private static void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // nothing else we can do
        }
    }

    /** Returns true when the database server can be reached with the configured credentials. */
    public static boolean ping() {
        try (Connection c = openConnection()) {
            return c.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }
}
