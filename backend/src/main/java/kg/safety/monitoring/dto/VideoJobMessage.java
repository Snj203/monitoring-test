package kg.safety.monitoring.dto;

import java.util.UUID;

/**
 * Message to the CV service: process this video.
 *
 * @param jobId     job id
 * @param bucket    bucket with the video
 * @param objectKey key of the video in the bucket
 */
public record VideoJobMessage(UUID jobId, String bucket, String objectKey) {
}
