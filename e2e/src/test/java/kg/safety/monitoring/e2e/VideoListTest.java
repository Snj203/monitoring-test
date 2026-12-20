package kg.safety.monitoring.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.Set;

import kg.safety.monitoring.e2e.api.VideoApi;
import kg.safety.monitoring.e2e.api.VideoJob;
import kg.safety.monitoring.e2e.components.VideoTable;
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
 * Scenario 3: an uploaded video is listed on the main page (FR-01). The video is created
 * through the API, so the test does not depend on the upload form or on other tests.
 */
@ExtendWith(WebDriverExtension.class)
class VideoListTest {

    private static final Set<String> STATUSES = Set.of(
            UiText.STATUS_QUEUED, UiText.STATUS_PROCESSING, UiText.STATUS_DONE, UiText.STATUS_FAILED);

    /**
     * The row of the test's own video shows its size and a status, and its link opens
     * the result page of the same job.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Uploaded video is listed and opens its result page")
    void listsUploadedVideo(WebDriver driver, BrowserConfig config) {
        VideoJob job = new VideoApi(config).upload(TestFiles.video());

        VideoTable.Row row = new VideosPage(driver, config).open().videos().waitForRow(job.originalFilename());

        assertEquals(sizeLabel(job.sizeBytes()), row.size());
        assertTrue(STATUSES.contains(row.status()), "unexpected status " + row.status());

        VideoResultPage result = row.open();

        assertEquals(job.id(), result.jobId());
        assertEquals(job.originalFilename(), result.filename());
    }

    /**
     * Formats a size the way the UI does ({@code formatSize} in {@code lib/format.ts}).
     *
     * @param bytes file size
     * @return text like {@code 0.0 MB}
     */
    private static String sizeLabel(long bytes) {
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024.0);
    }
}
