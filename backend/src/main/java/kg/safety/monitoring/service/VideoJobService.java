package kg.safety.monitoring.service;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.dto.VideoJobDetailsDto;
import kg.safety.monitoring.dto.VideoJobDto;
import kg.safety.monitoring.dto.VideoJobEvent;
import org.springframework.web.multipart.MultipartFile;

/**
 * Video upload and asynchronous processing (FR-01) and its results (FR-03).
 */
public interface VideoJobService {

    /**
     * Validates and stores a video, creates a job and sends it to the CV service.
     *
     * @param file uploaded file
     * @return the created job in status {@code QUEUED}, or {@code FAILED} if the queue rejected it
     * @throws kg.safety.monitoring.exception.InvalidVideoException if the file is not an accepted video
     * @throws kg.safety.monitoring.exception.StorageException      if the file cannot be stored
     */
    VideoJobDto upload(MultipartFile file);

    /**
     * @param limit maximum number of jobs, 1..200
     * @return latest jobs, newest first
     */
    List<VideoJobDto> list(int limit);

    /**
     * @param id job id
     * @return job with violations and playback links
     * @throws kg.safety.monitoring.exception.NotFoundException if there is no such job
     */
    VideoJobDetailsDto get(UUID id);

    /**
     * Opens the per-frame detections JSON written by the CV service.
     *
     * @param id job id
     * @return stream the caller must close
     * @throws kg.safety.monitoring.exception.NotFoundException if the job or its result does not exist
     */
    InputStream openDetections(UUID id);

    /**
     * Applies a status event from the CV service. Late, repeated or unknown events are ignored.
     *
     * @param event event from the CV service
     */
    void applyEvent(VideoJobEvent event);
}
