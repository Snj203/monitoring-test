package kg.safety.monitoring.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * An uploaded video and the state of its processing by the CV service (FR-01).
 */
@Entity
@Table(name = "video_job")
public class VideoJob {

    @Id
    private UUID id;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VideoJobStatus status;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "result_key")
    private String resultKey;

    @Column(name = "duration_sec")
    private Double durationSec;

    private Double fps;

    private Integer width;

    private Integer height;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startSec ASC")
    private List<Violation> violations = new ArrayList<>();

    /** Required by JPA. */
    protected VideoJob() {
    }

    /**
     * Creates a new job in status {@link VideoJobStatus#QUEUED}.
     *
     * @param id               job id, also used in object keys
     * @param originalFilename file name as uploaded by the user
     * @param objectKey        key of the video in object storage
     * @param sizeBytes        file size in bytes
     */
    public VideoJob(UUID id, String originalFilename, String objectKey, long sizeBytes) {
        this.id = id;
        this.originalFilename = originalFilename;
        this.objectKey = objectKey;
        this.sizeBytes = sizeBytes;
        this.status = VideoJobStatus.QUEUED;
    }

    /** Sets both timestamps before the first insert. */
    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    /** Refreshes the update timestamp. */
    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Replaces the violations of this job.
     *
     * @param newViolations violations reported by the CV service
     */
    public void replaceViolations(List<Violation> newViolations) {
        violations.clear();
        newViolations.forEach(v -> {
            v.setJob(this);
            violations.add(v);
        });
    }

    /**
     * Stores video metadata reported by the CV service.
     *
     * @param durationSec video length in seconds
     * @param fps         frames per second
     * @param width       frame width in pixels
     * @param height      frame height in pixels
     */
    public void setVideoInfo(Double durationSec, Double fps, Integer width, Integer height) {
        this.durationSec = durationSec;
        this.fps = fps;
        this.width = width;
        this.height = height;
    }

    public UUID getId() {
        return id;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public VideoJobStatus getStatus() {
        return status;
    }

    public void setStatus(VideoJobStatus status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getResultKey() {
        return resultKey;
    }

    public void setResultKey(String resultKey) {
        this.resultKey = resultKey;
    }

    public Double getDurationSec() {
        return durationSec;
    }

    public Double getFps() {
        return fps;
    }

    public Integer getWidth() {
        return width;
    }

    public Integer getHeight() {
        return height;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<Violation> getViolations() {
        return violations;
    }
}
