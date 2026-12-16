package kg.safety.monitoring.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the S3-compatible object storage (MinIO) that keeps videos, results and snapshots.
 *
 * @param endpoint        URL the backend uses to reach the storage
 * @param publicEndpoint  URL the browser uses; presigned links are built for this host
 * @param accessKey       storage access key
 * @param secretKey       storage secret key
 * @param bucket          bucket for all project objects
 * @param presignedUrlTtl lifetime of presigned download links
 */
@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        String endpoint,
        String publicEndpoint,
        String accessKey,
        String secretKey,
        String bucket,
        Duration presignedUrlTtl) {
}
