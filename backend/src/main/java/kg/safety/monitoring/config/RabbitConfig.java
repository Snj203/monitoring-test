package kg.safety.monitoring.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the durable queues shared with the CV service and the JSON message format.
 */
@Configuration
public class RabbitConfig {

    /**
     * Queue with video processing jobs (backend to CV service).
     *
     * @param props queue names
     * @return durable queue
     */
    @Bean
    public Queue videoJobsQueue(MessagingProperties props) {
        return new Queue(props.jobsQueue(), true);
    }

    /**
     * Queue with job status events (CV service to backend).
     *
     * @param props queue names
     * @return durable queue
     */
    @Bean
    public Queue videoEventsQueue(MessagingProperties props) {
        return new Queue(props.eventsQueue(), true);
    }

    /**
     * Messages are plain JSON, so the Python side does not need Java type headers.
     *
     * @return JSON converter used by templates and listeners
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
