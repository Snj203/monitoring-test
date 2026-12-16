package kg.safety.monitoring.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Turns exceptions into RFC 9457 problem responses with a message the user can act on.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final String maxUploadSize;

    /**
     * @param maxUploadSize configured upload limit, shown in the error message
     */
    public GlobalExceptionHandler(@Value("${spring.servlet.multipart.max-file-size}") String maxUploadSize) {
        this.maxUploadSize = maxUploadSize;
    }

    /**
     * @param e invalid upload
     * @return 400 with the reason
     */
    @ExceptionHandler(InvalidVideoException.class)
    public ProblemDetail invalidVideo(InvalidVideoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /**
     * @param e request without the {@code file} part
     * @return 400 with the reason
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ProblemDetail missingFile(MissingServletRequestPartException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "No file in the request (form field 'file').");
    }

    /**
     * @param e upload above the size limit
     * @return 413 with the limit
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail tooLarge(MaxUploadSizeExceededException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE,
                "File is too large. Maximum size is " + maxUploadSize + ".");
    }

    /**
     * @param e missing resource
     * @return 404
     */
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail notFound(NotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /**
     * @param e storage or queue failure
     * @return 503, details go to the log only
     */
    @ExceptionHandler({StorageException.class, AmqpException.class})
    public ProblemDetail unavailable(RuntimeException e) {
        log.error("Infrastructure error", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Storage or queue is unavailable. Try again later.");
    }
}
