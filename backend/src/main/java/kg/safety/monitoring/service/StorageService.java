package kg.safety.monitoring.service;

import java.io.InputStream;

/**
 * Object storage for videos, detection results and snapshots.
 */
public interface StorageService {

    /**
     * Creates the project bucket if it does not exist.
     *
     * @throws kg.safety.monitoring.exception.StorageException if the storage is unavailable
     */
    void ensureBucket();

    /**
     * Uploads an object.
     *
     * @param key         object key
     * @param content     object content; the caller closes it
     * @param size        content size in bytes
     * @param contentType MIME type
     * @throws kg.safety.monitoring.exception.StorageException if the upload fails
     */
    void put(String key, InputStream content, long size, String contentType);

    /**
     * Opens an object for reading.
     *
     * @param key object key
     * @return stream the caller must close
     * @throws kg.safety.monitoring.exception.StorageException if the object cannot be read
     */
    InputStream open(String key);

    /**
     * Builds a temporary download link for the browser.
     *
     * @param key object key
     * @return presigned URL on the public storage host
     * @throws kg.safety.monitoring.exception.StorageException if signing fails
     */
    String presignedGetUrl(String key);

    /**
     * @return name of the project bucket
     */
    String bucket();
}
