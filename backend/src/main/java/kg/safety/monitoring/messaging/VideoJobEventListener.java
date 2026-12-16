package kg.safety.monitoring.messaging;

import kg.safety.monitoring.dto.VideoJobEvent;
import kg.safety.monitoring.service.VideoJobService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Receives job status events from the CV service.
 */
@Component
public class VideoJobEventListener {

    private final VideoJobService service;

    /**
     * @param service applies events to jobs
     */
    public VideoJobEventListener(VideoJobService service) {
        this.service = service;
    }

    /**
     * Handles one event. Messages stay in the queue while the backend is down (NFR-06).
     *
     * @param event status event
     */
    @RabbitListener(queues = "${app.messaging.events-queue}")
    public void onEvent(VideoJobEvent event) {
        service.applyEvent(event);
    }
}
