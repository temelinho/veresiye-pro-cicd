package com.veresiyepro.db;

/** JDBC hatalarını sarmalayan çalışma zamanı istisnası. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
