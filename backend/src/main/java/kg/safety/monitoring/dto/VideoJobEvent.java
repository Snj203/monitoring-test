package kg.safety.monitoring.dto;

import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.entity.VideoJobStatus;

/**
 * Status event from the CV service about a video job.
 *
 * @param jobId        job id
 * @param status       new status
 * @param errorMessage reason of failure for {@code FAILED}
 * @param resultKey    key of the per-frame detections JSON for {@code DONE}
 * @param video        video metadata, may be {@code null}
 * @param violations   found violations for {@code DONE}, may be {@code null}
 */
public record VideoJobEvent(
        UUID jobId,
        VideoJobStatus status,
        String errorMessage,
        String resultKey,
        VideoInfo video,
        List<ViolationEvent> violations) {

    /**
     * Video metadata read by the CV service.
     *
     * @param durationSec length in seconds
     * @param fps         frame rate
     * @param width       frame width in pixels
     * @param height      frame height in pixels
     */
    public record VideoInfo(Double durationSec, Double fps, Integer width, Integer height) {
    }

    /**
     * One violation found by the CV service.
     *
     * @param itemType    violation type, e.g. {@code NO_HARDHAT}
     * @param startSec    first second it is seen
     * @param endSec      last second it is seen
     * @param confidence  detector confidence on the snapshot frame
     * @param box         normalized box {@code [x1, y1, x2, y2]}
     * @param snapshotKey key of the snapshot in object storage
     */
    public record ViolationEvent(
            String itemType,
            double startSec,
            double endSec,
            float confidence,
            float[] box,
            String snapshotKey) {
    }
}
