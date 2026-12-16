package kg.safety.monitoring.exception;

/**
 * The uploaded file is not an accepted video (wrong format, empty or broken). Mapped to HTTP 400.
 */
public class InvalidVideoException extends RuntimeException {

    /**
     * @param message explanation shown to the user
     */
    public InvalidVideoException(String message) {
        super(message);
    }
}
