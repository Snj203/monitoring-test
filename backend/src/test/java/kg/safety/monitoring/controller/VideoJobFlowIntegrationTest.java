package kg.safety.monitoring.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.TestcontainersConfiguration;
import kg.safety.monitoring.config.MessagingProperties;
import kg.safety.monitoring.dto.VideoJobEvent;
import kg.safety.monitoring.dto.VideoJobMessage;
import kg.safety.monitoring.entity.VideoJobStatus;
import kg.safety.monitoring.repository.VideoJobRepository;
import kg.safety.monitoring.service.StorageService;
import kg.safety.monitoring.testutil.VideoBytes;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * FR-01 end to end on the backend side with real PostgreSQL, RabbitMQ and MinIO:
 * upload -> storage -> queue message -> CV events -> status and violations in the API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class VideoJobFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private MessagingProperties queues;

    @Autowired
    private StorageService storage;

    @Autowired
    private VideoJobRepository repository;

    @Test
    void uploadedVideoIsStoredQueuedAndUpdatedByCvEvents() throws Exception {
        String body = mvc.perform(multipart("/api/videos")
                        .file(new MockMultipartFile("file", "site.mp4", "video/mp4", VideoBytes.mp4())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(body.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1"));

        VideoJobMessage message = rabbit.receiveAndConvert(queues.jobsQueue(), 10_000,
                new ParameterizedTypeReference<>() { });
        assertThat(message).isNotNull();
        assertThat(message.jobId()).isEqualTo(id);
        try (InputStream stored = storage.open(message.objectKey())) {
            assertThat(stored.readAllBytes()).isEqualTo(VideoBytes.mp4());
        }

        byte[] detections = "{\"frames\":[]}".getBytes(StandardCharsets.UTF_8);
        storage.put("results/" + id + "/detections.json", new ByteArrayInputStream(detections),
                detections.length, "application/json");
        sendEvent(new VideoJobEvent(id, VideoJobStatus.PROCESSING, null, null, null, null));
        sendEvent(new VideoJobEvent(id, VideoJobStatus.DONE, null, "results/" + id + "/detections.json",
                new VideoJobEvent.VideoInfo(60.0, 25.0, 1280, 720),
                List.of(new VideoJobEvent.ViolationEvent("NO_HARDHAT", 12.4, 15.0, 0.81f,
                        new float[] {0.1f, 0.2f, 0.3f, 0.6f}, "snapshots/" + id + "/0.jpg"))));
        awaitStatus(id, VideoJobStatus.DONE);

        mvc.perform(get("/api/videos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.durationSec").value(60.0))
                .andExpect(jsonPath("$.videoUrl").value(containsString(message.objectKey())))
                .andExpect(jsonPath("$.violations[0].itemType").value("NO_HARDHAT"))
                .andExpect(jsonPath("$.violations[0].startSec").value(12.4))
                .andExpect(jsonPath("$.violations[0].snapshotUrl").value(containsString("0.jpg")));
        mvc.perform(get("/api/videos/{id}/detections", id))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"frames\":[]}"));
    }

    @Test
    void lateProcessingEventDoesNotOverwriteDone() throws Exception {
        UUID id = uploadAndDrain();
        sendEvent(new VideoJobEvent(id, VideoJobStatus.DONE, null, null, null, List.of()));
        awaitStatus(id, VideoJobStatus.DONE);
        sendEvent(new VideoJobEvent(id, VideoJobStatus.PROCESSING, null, null, null, null));
        sendEvent(new VideoJobEvent(id, VideoJobStatus.FAILED, "late", null, null, null));
        Thread.sleep(500);
        assertThat(repository.findById(id).orElseThrow().getStatus()).isEqualTo(VideoJobStatus.DONE);
    }

    @Test
    void failedEventKeepsTheReason() throws Exception {
        UUID id = uploadAndDrain();
        sendEvent(new VideoJobEvent(id, VideoJobStatus.FAILED, "Video cannot be decoded.", null, null, null));
        awaitStatus(id, VideoJobStatus.FAILED);
        mvc.perform(get("/api/videos/{id}", id))
                .andExpect(jsonPath("$.errorMessage").value("Video cannot be decoded."));
    }

    @Test
    void wrongFormatIsRejectedWithClearError() throws Exception {
        mvc.perform(multipart("/api/videos")
                        .file(new MockMultipartFile("file", "report.pdf", "application/pdf", "%PDF-1.7".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("MP4, MOV or AVI")));
    }

    @Test
    void unknownVideoIs404() throws Exception {
        mvc.perform(get("/api/videos/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private UUID uploadAndDrain() throws Exception {
        String body = mvc.perform(multipart("/api/videos")
                        .file(new MockMultipartFile("file", "a.mp4", "video/mp4", VideoBytes.mp4())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(body.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1"));
        rabbit.receive(queues.jobsQueue(), 5_000);
        return id;
    }

    private void sendEvent(VideoJobEvent event) {
        rabbit.convertAndSend("", queues.eventsQueue(), event);
    }

    private void awaitStatus(UUID id, VideoJobStatus expected) {
        await().atMost(Duration.ofSeconds(10))
                .until(() -> repository.findById(id).map(j -> j.getStatus() == expected).orElse(false));
    }
}
