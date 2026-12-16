package kg.safety.monitoring.dto;

import java.time.Instant;
import java.util.UUID;
import kg.safety.monitoring.entity.VideoJobStatus;

/**
 * Short view of a video job for lists and upload responses.
 *
 * @param id               job id
 * @param originalFilename uploaded file name
 * @param sizeBytes        file size in bytes
 * @param status           processing status
 * @param errorMessage     reason of failure, {@code null} unless {@code FAILED}
 * @param createdAt        upload time
 * @param updatedAt        last status change
 */
public record VideoJobDto(
        UUID id,
        String originalFilename,
        long sizeBytes,
        VideoJobStatus status,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt) {
}
