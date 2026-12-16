package kg.safety.monitoring.exception;

/**
 * The requested resource does not exist. Mapped to HTTP 404.
 */
public class NotFoundException extends RuntimeException {

    /**
     * @param message what was not found
     */
    public NotFoundException(String message) {
        super(message);
    }
}
