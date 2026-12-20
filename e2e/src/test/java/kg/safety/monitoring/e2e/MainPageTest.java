package kg.safety.monitoring.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import kg.safety.monitoring.e2e.components.VideoTable;
import kg.safety.monitoring.e2e.config.BrowserConfig;
import kg.safety.monitoring.e2e.driver.WebDriverExtension;
import kg.safety.monitoring.e2e.pages.UiText;
import kg.safety.monitoring.e2e.pages.VideoResultPage;
import kg.safety.monitoring.e2e.pages.VideosPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

/**
 * Scenario 1: the main page opens and its parts work. No data is created.
 */
@ExtendWith(WebDriverExtension.class)
class MainPageTest {

    /**
     * The header shows the application title.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Main page opens with the application title")
    void showsAppTitle(WebDriver driver, BrowserConfig config) {
        VideosPage page = new VideosPage(driver, config).open();

        assertEquals(UiText.APP_TITLE, page.header().brandText());
    }

    /**
     * The upload card with a file input is rendered.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Upload form is shown")
    void showsUploadForm(WebDriver driver, BrowserConfig config) {
        VideosPage page = new VideosPage(driver, config).open();

        assertTrue(page.uploadForm().isShown(), "upload form with a file input is expected");
    }

    /**
     * The list loads from the backend through nginx. Whether it is empty depends on
     * other tests, so only the absence of an error is checked.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Video list loads from the backend")
    void loadsVideoList(WebDriver driver, BrowserConfig config) {
        VideosPage page = new VideosPage(driver, config).open();

        assertNotEquals(VideoTable.State.ERROR, page.videos().waitLoaded(), "backend is not reachable from the UI");
    }

    /**
     * The "Видео" link leads back to the main page from another page.
     *
     * @param driver browser of the test
     * @param config browser settings
     */
    @Test
    @DisplayName("Navigation link leads to the main page")
    void navigatesHome(WebDriver driver, BrowserConfig config) {
        VideoResultPage result = new VideoResultPage(driver, config).open(UUID.randomUUID());

        VideosPage page = result.header().goToVideos();

        assertEquals("/", page.currentPath());
    }
}
