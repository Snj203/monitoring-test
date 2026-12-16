package kg.safety.monitoring.messaging;

import kg.safety.monitoring.config.MessagingProperties;
import kg.safety.monitoring.dto.VideoJobMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Sends video processing jobs to the CV service through RabbitMQ.
 */
@Component
public class VideoJobPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final MessagingProperties props;

    /**
     * @param rabbitTemplate template with the JSON converter
     * @param props          queue names
     */
    public VideoJobPublisher(RabbitTemplate rabbitTemplate, MessagingProperties props) {
        this.rabbitTemplate = rabbitTemplate;
        this.props = props;
    }

    /**
     * Publishes a job to the jobs queue (default exchange, routing key = queue name).
     *
     * @param message job to process
     * @throws org.springframework.amqp.AmqpException if the broker is unavailable
     */
    public void publish(VideoJobMessage message) {
        rabbitTemplate.convertAndSend("", props.jobsQueue(), message);
    }
}
