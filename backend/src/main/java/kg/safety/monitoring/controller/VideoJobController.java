package kg.safety.monitoring.controller;

import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import kg.safety.monitoring.dto.VideoJobDetailsDto;
import kg.safety.monitoring.dto.VideoJobDto;
import kg.safety.monitoring.service.VideoJobService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST API for video upload and processing results (FR-01, FR-03).
 */
@RestController
@RequestMapping("/api/videos")
public class VideoJobController {

    private final VideoJobService service;

    /**
     * @param service video job logic
     */
    public VideoJobController(VideoJobService service) {
        this.service = service;
    }

    /**
     * Uploads a video and queues it for processing.
     *
     * @param file MP4, MOV or AVI file in the form field {@code file}
     * @return 201 with the created job
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VideoJobDto> upload(@RequestPart("file") MultipartFile file) {
        VideoJobDto job = service.upload(file);
        return ResponseEntity.created(URI.create("/api/videos/" + job.id())).body(job);
    }

    /**
     * @param limit maximum number of jobs
     * @return latest jobs, newest first
     */
    @GetMapping
    public List<VideoJobDto> list(@RequestParam(defaultValue = "50") int limit) {
        return service.list(limit);
    }

    /**
     * @param id job id
     * @return job with violations and links
     */
    @GetMapping("/{id}")
    public VideoJobDetailsDto get(@PathVariable UUID id) {
        return service.get(id);
    }

    /**
     * Streams the per-frame detections JSON so the player can draw boxes.
     *
     * @param id job id
     * @return JSON document produced by the CV service
     */
    @GetMapping(value = "/{id}/detections", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<InputStreamResource> detections(@PathVariable UUID id) {
        InputStream in = service.openDetections(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(new InputStreamResource(in));
    }
}
