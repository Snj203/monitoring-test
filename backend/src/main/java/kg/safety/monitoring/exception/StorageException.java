package kg.safety.monitoring.exception;

/**
 * Object storage is unavailable or an operation on it failed. Mapped to HTTP 503.
 */
public class StorageException extends RuntimeException {

    /**
     * @param message what failed
     * @param cause   original error from the storage client
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
