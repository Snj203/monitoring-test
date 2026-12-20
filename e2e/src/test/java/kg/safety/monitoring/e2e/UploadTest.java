package kg.safety.monitoring.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Set;

import kg.safety.monitoring.e2e.api.VideoApi;
import kg.safety.monitoring.e2e.api.VideoJob;
import kg.safety.monitoring.e2e.config.BrowserConfig;
import kg.safety.monitoring.e2e.data.TestFiles;
import kg.safety.monitoring.e2e.driver.WebDriverExtension;
import kg.safety.monitoring.e2e.pages.UiText;
import kg.safety.monitoring.e2e.pages.VideoResultPage;
import kg.safety.monitoring.e2e.pages.VideosPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

/**
 * Scenarios 2, 4, 5: upload through the UI (FR-01). Each test uploads its own file with a
 * unique name and checks the backend through the API for that name only.
 */
@ExtendWith(WebDriverExtension.class)
class UploadTest {

    /** Any status except a failure is fine right after upload: the tiny video may already be done. */
    private static final Set<String> STATUS_AFTER_UPLOAD =
            Set.of(UiText.STATUS_QUEUED, UiText.STATUS_PROCESSING, UiText.STATUS_DONE);

    /**
     * Scenario 2: a valid video is uploaded, the browser goes to its result page and the
     * backend has a job with the same name.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Valid video is uploaded and its result page opens")
    void uploadsVideo(WebDriver driver, BrowserConfig config) {
        Path file = TestFiles.video();

        VideoResultPage result = new VideosPage(driver, config).open().upload(file);

        assertEquals(TestFiles.nameOf(file), result.filename());
        assertTrue(STATUS_AFTER_UPLOAD.contains(result.status()), "unexpected status " + result.status());
        VideoJob job = new VideoApi(config).find(result.jobId()).orElseThrow();
        assertEquals(TestFiles.nameOf(file), job.originalFilename());
    }

    /**
     * Scenario 4: a file with another extension is rejected in the browser; nothing reaches
     * the backend.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Wrong file type is rejected in the browser")
    void rejectsWrongType(WebDriver driver, BrowserConfig config) {
        Path file = TestFiles.textFile();
        VideosPage page = new VideosPage(driver, config).open();

        page.uploadForm().choose(file);

        assertEquals(UiText.UPLOAD_WRONG_TYPE, page.uploadForm().waitForError());
        assertEquals("/", page.currentPath());
        assertFalse(new VideoApi(config).existsByFilename(TestFiles.nameOf(file)), "no job may be created");
    }

    /**
     * Scenario 5: an {@code .mp4} with text inside passes the browser check, the backend
     * answers 400 and the form shows its message; no job is stored.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Fake MP4 is rejected by the backend")
    void rejectsFakeMp4(WebDriver driver, BrowserConfig config) {
        Path file = TestFiles.fakeVideo();
        VideosPage page = new VideosPage(driver, config).open();

        page.uploadForm().choose(file);

        assertEquals(UiText.SERVER_INVALID_MP4, page.uploadForm().waitForError());
        assertEquals("/", page.currentPath());
        assertFalse(new VideoApi(config).existsByFilename(TestFiles.nameOf(file)), "no job may be created");
    }
}
