package kg.safety.monitoring.e2e.api;

import java.util.UUID;

/**
 * Video job as returned by {@code /api/videos}; only the fields the tests use.
 *
 * @param id               job id
 * @param originalFilename name of the uploaded file
 * @param sizeBytes        file size
 * @param status           {@code QUEUED}, {@code PROCESSING}, {@code DONE} or {@code FAILED}
 * @param errorMessage     reason of a failure, otherwise {@code null}
 */
public record VideoJob(UUID id, String originalFilename, long sizeBytes, String status, String errorMessage) {
}
