package kg.safety.monitoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Names of the RabbitMQ queues shared with the CV service.
 *
 * @param jobsQueue   queue the backend publishes video processing jobs to
 * @param eventsQueue queue the CV service publishes job status events to
 */
@ConfigurationProperties(prefix = "app.messaging")
public record MessagingProperties(String jobsQueue, String eventsQueue) {
}
