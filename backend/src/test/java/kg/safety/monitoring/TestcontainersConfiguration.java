package kg.safety.monitoring;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real PostgreSQL, RabbitMQ and MinIO in Docker for integration tests and for local runs
 * through {@link TestMonitoringBackendApplication}. Image versions match docker-compose.yml.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /**
     * @return PostgreSQL container wired into the datasource
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    }

    /**
     * @return RabbitMQ container wired into Spring AMQP
     */
    @Bean
    @ServiceConnection
    RabbitMQContainer rabbitContainer() {
        return new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management-alpine"));
    }

    /**
     * MinIO built by Chainguard: the official minio/minio image is no longer published.
     *
     * @return MinIO container
     */
    @Bean
    MinIOContainer minioContainer() {
        return new MinIOContainer(DockerImageName.parse("cgr.dev/chainguard/minio:latest")
                .asCompatibleSubstituteFor("minio/minio"));
    }

    /**
     * Points the storage settings to the MinIO container.
     *
     * @param minio running MinIO container
     * @return registrar that sets {@code app.storage.*}
     */
    @Bean
    DynamicPropertyRegistrar minioProperties(MinIOContainer minio) {
        return registry -> {
            registry.add("app.storage.endpoint", minio::getS3URL);
            registry.add("app.storage.public-endpoint", minio::getS3URL);
            registry.add("app.storage.access-key", minio::getUserName);
            registry.add("app.storage.secret-key", minio::getPassword);
        };
    }
}
