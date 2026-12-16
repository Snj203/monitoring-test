package kg.safety.monitoring.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.entity.VideoJobStatus;

/**
 * Full view of a processed video for the result page (FR-03).
 *
 * @param id               job id
 * @param originalFilename uploaded file name
 * @param sizeBytes        file size in bytes
 * @param status           processing status
 * @param errorMessage     reason of failure, {@code null} unless {@code FAILED}
 * @param durationSec      video length in seconds, known after processing
 * @param fps              video frame rate
 * @param width            frame width in pixels
 * @param height           frame height in pixels
 * @param createdAt        upload time
 * @param updatedAt        last status change
 * @param videoUrl         temporary link to play the original video
 * @param detectionsUrl    API path with per-frame boxes, {@code null} until {@code DONE}
 * @param violations       violations ordered by time
 */
public record VideoJobDetailsDto(
        UUID id,
        String originalFilename,
        long sizeBytes,
        VideoJobStatus status,
        String errorMessage,
        Double durationSec,
        Double fps,
        Integer width,
        Integer height,
        Instant createdAt,
        Instant updatedAt,
        String videoUrl,
        String detectionsUrl,
        List<ViolationDto> violations) {
}
