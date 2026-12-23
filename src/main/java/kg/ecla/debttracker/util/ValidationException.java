package kg.ecla.debttracker.util;

/** A form value is wrong; the message is shown to the user as is. */
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }
}
