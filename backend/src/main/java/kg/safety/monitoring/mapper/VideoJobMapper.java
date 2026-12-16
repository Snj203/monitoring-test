package kg.safety.monitoring.mapper;

import kg.safety.monitoring.dto.VideoJobDetailsDto;
import kg.safety.monitoring.dto.VideoJobDto;
import kg.safety.monitoring.dto.ViolationDto;
import kg.safety.monitoring.entity.VideoJob;
import kg.safety.monitoring.entity.VideoJobStatus;
import kg.safety.monitoring.entity.Violation;
import kg.safety.monitoring.service.StorageService;
import org.springframework.stereotype.Component;

/**
 * Maps video job entities to API DTOs and adds temporary storage links.
 */
@Component
public class VideoJobMapper {

    private final StorageService storage;

    /**
     * @param storage used to sign links to videos and snapshots
     */
    public VideoJobMapper(StorageService storage) {
        this.storage = storage;
    }

    /**
     * @param job entity
     * @return short view without links
     */
    public VideoJobDto toDto(VideoJob job) {
        return new VideoJobDto(job.getId(), job.getOriginalFilename(), job.getSizeBytes(), job.getStatus(),
                job.getErrorMessage(), job.getCreatedAt(), job.getUpdatedAt());
    }

    /**
     * @param job entity with loaded violations
     * @return full view with playback and snapshot links
     */
    public VideoJobDetailsDto toDetails(VideoJob job) {
        String detectionsUrl = job.getStatus() == VideoJobStatus.DONE && job.getResultKey() != null
                ? "/api/videos/" + job.getId() + "/detections"
                : null;
        return new VideoJobDetailsDto(job.getId(), job.getOriginalFilename(), job.getSizeBytes(), job.getStatus(),
                job.getErrorMessage(), job.getDurationSec(), job.getFps(), job.getWidth(), job.getHeight(),
                job.getCreatedAt(), job.getUpdatedAt(), storage.presignedGetUrl(job.getObjectKey()), detectionsUrl,
                job.getViolations().stream().map(this::toDto).toList());
    }

    private ViolationDto toDto(Violation v) {
        String snapshotUrl = v.getSnapshotKey() != null ? storage.presignedGetUrl(v.getSnapshotKey()) : null;
        return new ViolationDto(v.getId(), v.getItemType(), v.getStartSec(), v.getEndSec(), v.getConfidence(),
                v.getBox(), snapshotUrl);
    }
}
