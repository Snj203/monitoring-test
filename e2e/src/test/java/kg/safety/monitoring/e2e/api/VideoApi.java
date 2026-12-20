package kg.safety.monitoring.e2e.api;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * REST client of {@code /api/videos} for preparing and checking test data without the UI.
 *
 * <p>Tests use it to create the data they need (arrange step) and to check what the
 * backend stored. Each test creates its own videos with unique names, so tests never
 * depend on rows made by other tests.
 */
public class VideoApi {

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final BrowserConfig config;

    /**
     * Creates the client.
     *
     * @param config settings with the API address
     */
    public VideoApi(BrowserConfig config) {
        this.config = config;
    }

    /**
     * Uploads a video as {@code multipart/form-data}, the same request the UI sends.
     *
     * @param file video file; its name becomes {@code originalFilename}
     * @return the created job
     * @throws IllegalStateException if the backend does not answer 201
     */
    public VideoJob upload(Path file) {
        String boundary = "e2e-" + UUID.randomUUID();
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.apiUrl("/api/videos")))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipart(boundary, file)))
                .build();
        HttpResponse<String> response = send(request);
        if (response.statusCode() != 201) {
            throw new IllegalStateException("Upload of " + file.getFileName() + " returned "
                    + response.statusCode() + ": " + response.body());
        }
        return JSON.readValue(response.body(), VideoJob.class);
    }

    /**
     * Loads one job.
     *
     * @param id job id
     * @return the job, or empty for 404
     * @throws IllegalStateException on any other non-200 answer
     */
    public Optional<VideoJob> find(UUID id) {
        HttpResponse<String> response = send(get("/api/videos/" + id));
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        check(response);
        return Optional.of(JSON.readValue(response.body(), VideoJob.class));
    }

    /**
     * Lists the latest jobs.
     *
     * @return up to 200 jobs, newest first
     * @throws IllegalStateException if the backend does not answer 200
     */
    public List<VideoJob> list() {
        HttpResponse<String> response = send(get("/api/videos?limit=200"));
        check(response);
        return List.of(JSON.readValue(response.body(), VideoJob[].class));
    }

    /**
     * Checks whether a job with this file name exists.
     *
     * @param filename original file name
     * @return {@code true} if the latest jobs contain it
     */
    public boolean existsByFilename(String filename) {
        return list().stream().anyMatch(job -> filename.equals(job.originalFilename()));
    }

    /**
     * Builds a GET request.
     *
     * @param path API path
     * @return the request
     */
    private HttpRequest get(String path) {
        return HttpRequest.newBuilder(URI.create(config.apiUrl(path))).GET().build();
    }

    /**
     * Sends a request and reads the body as text.
     *
     * @param request request to send
     * @return the response
     * @throws IllegalStateException if the request cannot be sent
     */
    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Request to " + request.uri() + " failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling " + request.uri(), e);
        }
    }

    /**
     * Fails on a non-200 answer.
     *
     * @param response response to check
     * @throws IllegalStateException if the status is not 200
     */
    private static void check(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new IllegalStateException(response.request().uri() + " returned "
                    + response.statusCode() + ": " + response.body());
        }
    }

    /**
     * Encodes one file as a multipart body with the form field {@code file}.
     *
     * @param boundary multipart boundary
     * @param file     file to send
     * @return the request body
     * @throws IllegalStateException if the file cannot be read
     */
    private static byte[] multipart(String boundary, Path file) {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        String head = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getFileName() + "\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n";
        try {
            body.write(head.getBytes(StandardCharsets.UTF_8));
            body.write(Files.readAllBytes(file));
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        return body.toByteArray();
    }
}
