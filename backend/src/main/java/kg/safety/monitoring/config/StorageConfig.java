package kg.safety.monitoring.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates MinIO clients: one for server-side access and one that only signs links for the browser.
 */
@Configuration
public class StorageConfig {

    /** Region is fixed so that signing a link never needs a network call. */
    private static final String REGION = "us-east-1";

    /**
     * Client used by the backend to read and write objects.
     *
     * @param props storage settings
     * @return client bound to the internal endpoint
     */
    @Bean
    @Qualifier("internal")
    public MinioClient minioClient(StorageProperties props) {
        return MinioClient.builder()
                .endpoint(props.endpoint())
                .credentials(props.accessKey(), props.secretKey())
                .region(REGION)
                .build();
    }

    /**
     * Client used only to sign download links for the browser, so the links point to the public host.
     *
     * @param props storage settings
     * @return client bound to the public endpoint
     */
    @Bean
    @Qualifier("presign")
    public MinioClient presignMinioClient(StorageProperties props) {
        return MinioClient.builder()
                .endpoint(props.publicEndpoint())
                .credentials(props.accessKey(), props.secretKey())
                .region(REGION)
                .build();
    }
}
