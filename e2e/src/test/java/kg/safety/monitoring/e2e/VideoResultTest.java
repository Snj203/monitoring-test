package kg.safety.monitoring.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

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
 * Scenarios 6 and 7: the result page (FR-03).
 */
@ExtendWith(WebDriverExtension.class)
class VideoResultTest {

    /**
     * Scenario 6: an id that does not exist shows "not found", and the back link returns
     * to the main page.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Unknown video shows 'not found' and the back link works")
    void showsNotFound(WebDriver driver, BrowserConfig config) {
        VideoResultPage result = new VideoResultPage(driver, config).open(UUID.randomUUID());

        assertEquals(UiText.NOT_FOUND, result.errorText());

        VideosPage page = result.back();

        assertEquals("/", page.currentPath());
    }

    /**
     * Scenario 7: the whole pipeline. The test video (no people) goes through the queue and
     * the CV service; the page updates by itself to "Готово" with no violations, the player
     * has a source and the boxes checkbox switches.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Processed video shows the result without violations")
    void showsProcessedVideo(WebDriver driver, BrowserConfig config) {
        VideoApi api = new VideoApi(config);
        VideoJob job = api.upload(TestFiles.video());

        VideoResultPage result = new VideoResultPage(driver, config).open(job.id());
        String status = result.waitForFinalStatus();

        assertEquals(UiText.STATUS_DONE, status,
                () -> "processing failed: " + api.find(job.id()).map(VideoJob::errorMessage).orElse("?"));
        assertEquals("DONE", api.find(job.id()).orElseThrow().status());
        assertEquals(UiText.VIOLATIONS_TITLE + " (0)", result.violationsHeading());
        assertTrue(result.noViolationsShown(), "the 'no violations' text is expected");
        assertFalse(result.videoSrc().isBlank(), "the player needs a video source");

        assertTrue(result.boxesShown(), "boxes are on by default");
        assertFalse(result.toggleBoxes().boxesShown(), "boxes are off after a click");
    }
}
