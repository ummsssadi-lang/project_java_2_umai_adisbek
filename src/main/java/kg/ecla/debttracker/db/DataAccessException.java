package kg.ecla.debttracker.db;

/**
 * Thrown by the DAO layer when the database or decryption fails.
 * Controllers catch it and show a friendly message instead of a stack trace.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
