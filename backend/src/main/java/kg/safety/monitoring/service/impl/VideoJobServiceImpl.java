package kg.safety.monitoring.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.dto.VideoJobDetailsDto;
import kg.safety.monitoring.dto.VideoJobDto;
import kg.safety.monitoring.dto.VideoJobEvent;
import kg.safety.monitoring.dto.VideoJobMessage;
import kg.safety.monitoring.entity.VideoJob;
import kg.safety.monitoring.entity.VideoJobStatus;
import kg.safety.monitoring.entity.Violation;
import kg.safety.monitoring.exception.InvalidVideoException;
import kg.safety.monitoring.exception.NotFoundException;
import kg.safety.monitoring.mapper.VideoJobMapper;
import kg.safety.monitoring.messaging.VideoJobPublisher;
import kg.safety.monitoring.repository.VideoJobRepository;
import kg.safety.monitoring.service.StorageService;
import kg.safety.monitoring.service.VideoJobService;
import kg.safety.monitoring.validation.VideoFileValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@link VideoJobService} implementation: storage first, then the database row, then the queue message,
 * so the CV service never gets a job whose file is missing.
 */
@Service
public class VideoJobServiceImpl implements VideoJobService {

    private static final Logger log = LoggerFactory.getLogger(VideoJobServiceImpl.class);
    private static final int MAX_LIST = 200;

    private final VideoJobRepository repository;
    private final StorageService storage;
    private final VideoJobPublisher publisher;
    private final VideoFileValidator validator;
    private final VideoJobMapper mapper;

    /**
     * @param repository job repository
     * @param storage    object storage
     * @param publisher  sends jobs to the CV service
     * @param validator  upload format check
     * @param mapper     entity to DTO mapping
     */
    public VideoJobServiceImpl(VideoJobRepository repository, StorageService storage, VideoJobPublisher publisher,
                               VideoFileValidator validator, VideoJobMapper mapper) {
        this.repository = repository;
        this.storage = storage;
        this.publisher = publisher;
        this.validator = validator;
        this.mapper = mapper;
    }

    @Override
    public VideoJobDto upload(MultipartFile file) {
        String extension = validator.validate(file);
        UUID id = UUID.randomUUID();
        String key = "videos/" + id + "." + extension;
        try (InputStream in = file.getInputStream()) {
            storage.put(key, in, file.getSize(), contentType(extension));
        } catch (IOException e) {
            throw new InvalidVideoException("File could not be read.");
        }
        VideoJob job = repository.save(new VideoJob(id, file.getOriginalFilename(), key, file.getSize()));
        try {
            publisher.publish(new VideoJobMessage(id, storage.bucket(), key));
        } catch (AmqpException e) {
            log.error("Job {} could not be queued", id, e);
            job.setStatus(VideoJobStatus.FAILED);
            job.setErrorMessage("Queue is unavailable, the video was not sent for processing.");
            job = repository.save(job);
        }
        return mapper.toDto(job);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VideoJobDto> list(int limit) {
        int size = Math.clamp(limit, 1, MAX_LIST);
        return repository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, size)).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VideoJobDetailsDto get(UUID id) {
        return mapper.toDetails(findWithViolations(id));
    }

    @Override
    @Transactional(readOnly = true)
    public InputStream openDetections(UUID id) {
        VideoJob job = repository.findById(id).orElseThrow(() -> notFound(id));
        if (job.getResultKey() == null) {
            throw new NotFoundException("Video " + id + " has no detection results yet.");
        }
        return storage.open(job.getResultKey());
    }

    @Override
    @Transactional
    public void applyEvent(VideoJobEvent event) {
        if (event.jobId() == null || event.status() == null) {
            log.warn("Ignoring malformed event {}", event);
            return;
        }
        VideoJob job = repository.findWithViolationsById(event.jobId()).orElse(null);
        if (job == null) {
            log.warn("Ignoring event for unknown job {}", event.jobId());
            return;
        }
        if (!job.getStatus().canMoveTo(event.status())) {
            log.info("Ignoring {} -> {} for job {}", job.getStatus(), event.status(), job.getId());
            return;
        }
        job.setStatus(event.status());
        if (event.video() != null) {
            var v = event.video();
            job.setVideoInfo(v.durationSec(), v.fps(), v.width(), v.height());
        }
        switch (event.status()) {
            case DONE -> {
                job.setResultKey(event.resultKey());
                job.replaceViolations(toViolations(event.violations()));
            }
            case FAILED -> job.setErrorMessage(
                    event.errorMessage() != null ? event.errorMessage() : "Processing failed.");
            default -> { }
        }
        log.info("Job {} is {}", job.getId(), job.getStatus());
    }

    /**
     * @param id job id
     * @return job with violations
     * @throws NotFoundException if there is no such job
     */
    private VideoJob findWithViolations(UUID id) {
        return repository.findWithViolationsById(id).orElseThrow(() -> notFound(id));
    }

    /**
     * @param id job id
     * @return 404 error for this job
     */
    private static NotFoundException notFound(UUID id) {
        return new NotFoundException("Video " + id + " not found.");
    }

    /**
     * Converts event violations to entities, skipping entries without a type or a 4-value box.
     *
     * @param events violations from the CV service, may be {@code null}
     * @return entities not yet attached to a job
     */
    private static List<Violation> toViolations(List<VideoJobEvent.ViolationEvent> events) {
        if (events == null) {
            return List.of();
        }
        return events.stream()
                .filter(e -> e.itemType() != null && e.box() != null && e.box().length == 4)
                .map(e -> new Violation(e.itemType(), e.startSec(), e.endSec(), e.confidence(), e.box(),
                        e.snapshotKey()))
                .toList();
    }

    /**
     * @param extension validated extension
     * @return MIME type stored with the object, so the browser can play it
     */
    private static String contentType(String extension) {
        return switch (extension) {
            case "mov" -> "video/quicktime";
            case "avi" -> "video/x-msvideo";
            default -> "video/mp4";
        };
    }
}
