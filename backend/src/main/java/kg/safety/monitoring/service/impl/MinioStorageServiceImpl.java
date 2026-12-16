package kg.safety.monitoring.service.impl;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import java.io.InputStream;
import kg.safety.monitoring.config.StorageProperties;
import kg.safety.monitoring.exception.StorageException;
import kg.safety.monitoring.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * {@link StorageService} on MinIO (S3 API).
 */
@Service
public class MinioStorageServiceImpl implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioStorageServiceImpl.class);

    /** Multipart chunk for uploads of known size. */
    private static final long PART_SIZE = 10L * 1024 * 1024;

    private final MinioClient client;
    private final MinioClient presignClient;
    private final StorageProperties props;

    /**
     * @param client        client for the internal endpoint
     * @param presignClient client that signs links for the public endpoint
     * @param props         storage settings
     */
    public MinioStorageServiceImpl(@Qualifier("internal") MinioClient client,
                                   @Qualifier("presign") MinioClient presignClient,
                                   StorageProperties props) {
        this.client = client;
        this.presignClient = presignClient;
        this.props = props;
    }

    /** Creates the bucket on startup; a failure is logged, uploads will report it later. */
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        try {
            ensureBucket();
        } catch (StorageException e) {
            log.warn("Bucket check failed on startup: {}", e.getMessage());
        }
    }

    @Override
    public void ensureBucket() {
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(props.bucket()).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(props.bucket()).build());
                log.info("Created bucket {}", props.bucket());
            }
        } catch (Exception e) {
            throw new StorageException("Bucket check failed", e);
        }
    }

    @Override
    public void put(String key, InputStream content, long size, String contentType) {
        try {
            client.putObject(PutObjectArgs.builder()
                    .bucket(props.bucket())
                    .object(key)
                    .stream(content, size, size > PART_SIZE ? PART_SIZE : -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Upload failed: " + key, e);
        }
    }

    @Override
    public InputStream open(String key) {
        try {
            return client.getObject(GetObjectArgs.builder().bucket(props.bucket()).object(key).build());
        } catch (Exception e) {
            throw new StorageException("Read failed: " + key, e);
        }
    }

    @Override
    public String presignedGetUrl(String key) {
        try {
            return presignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(props.bucket())
                    .object(key)
                    .expiry((int) props.presignedUrlTtl().toSeconds())
                    .build());
        } catch (Exception e) {
            throw new StorageException("Signing failed: " + key, e);
        }
    }

    @Override
    public String bucket() {
        return props.bucket();
    }
}
