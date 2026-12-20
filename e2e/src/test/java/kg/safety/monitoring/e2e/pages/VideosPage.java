package kg.safety.monitoring.e2e.pages;

import java.nio.file.Path;

import kg.safety.monitoring.e2e.components.UploadForm;
import kg.safety.monitoring.e2e.components.VideoTable;
import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.WebDriver;

/**
 * Main page: upload form and the list of uploaded videos (FR-01).
 */
public class VideosPage extends BasePage {

    /**
     * Creates the page object; does not navigate.
     *
     * @param driver browser session
     * @param config settings with the base URL and timeouts
     */
    public VideosPage(WebDriver driver, BrowserConfig config) {
        super(driver, config);
    }

    /**
     * Opens the page and waits until it is rendered.
     *
     * @return this page
     * @throws org.openqa.selenium.TimeoutException if the page does not render in time
     */
    public VideosPage open() {
        navigate("/");
        return waitShown();
    }

    /**
     * Waits until the header and the upload form are rendered.
     *
     * @return this page
     * @throws org.openqa.selenium.TimeoutException if they do not appear in time
     */
    public VideosPage waitShown() {
        header().waitShown();
        uploadForm().isShown();
        return this;
    }

    /**
     * Returns the upload card.
     *
     * @return upload form component
     */
    public UploadForm uploadForm() {
        return new UploadForm(wait);
    }

    /**
     * Returns the list of uploaded videos.
     *
     * @return video table component
     */
    public VideoTable videos() {
        return new VideoTable(driver, config, wait);
    }

    /**
     * Uploads a file through the form and waits for the redirect to its result page.
     *
     * @param file video to upload
     * @return the result page of the new job
     * @throws org.openqa.selenium.TimeoutException if the page does not change in time
     */
    public VideoResultPage upload(Path file) {
        uploadForm().choose(file);
        wait.until(d -> VideoResultPage.isResultPath(currentPath()));
        return new VideoResultPage(driver, config).waitLoaded();
    }
}
