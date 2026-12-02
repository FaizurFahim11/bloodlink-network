package com.bloodlink.db;

/**
 * Unchecked wrapper for {@link java.sql.SQLException} so that DAO callers are not
 * forced to handle checked exceptions; the UI layer converts it into a friendly message.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
