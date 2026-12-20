package kg.safety.monitoring.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import kg.safety.monitoring.e2e.driver.WebDriverExtension;
import kg.safety.monitoring.e2e.pages.VideosPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;

/**
 * Smoke tests of the main page in a headless browser against the running system.
 */
@ExtendWith(WebDriverExtension.class)
class VideosPageSmokeTest {

    private VideosPage page;

    /**
     * Opens the main page in this test's browser.
     *
     * @param driver browser session of the test
     * @param config browser settings
     */
    @BeforeEach
    void openPage(WebDriver driver, BrowserConfig config) {
        page = new VideosPage(driver, config).open();
    }

    /** The page loads and the header shows the application title. */
    @Test
    @DisplayName("Main page opens with the application title")
    void showsAppTitle() {
        assertEquals(VideosPage.APP_TITLE, page.brandText());
    }

    /** The upload form with a file input is rendered. */
    @Test
    @DisplayName("Upload form is shown")
    void showsUploadForm() {
        assertTrue(page.isUploadFormShown(), "upload form with a file input is expected");
    }

    /** The list loads from the backend through nginx: a table or the empty text, no error. */
    @Test
    @DisplayName("Video list loads from the backend")
    void loadsVideoList() {
        assertNotEquals(VideosPage.ListState.ERROR, page.waitForList(), "backend is not reachable from the UI");
    }
}
