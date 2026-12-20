package kg.safety.monitoring.e2e.pages;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page object of the main page: upload form and the list of uploaded videos (FR-01).
 */
public class VideosPage {

    /** Application title in the header. */
    public static final String APP_TITLE = "Мониторинг СИЗ";

    /** Heading of the upload form. */
    public static final String UPLOAD_TITLE = "Загрузить видео";

    /** Heading of the video list. */
    public static final String LIST_TITLE = "Загруженные видео";

    /** Text shown when no video has been uploaded. */
    public static final String LIST_EMPTY = "Пока нет видео — загрузите первое.";

    private static final By BRAND = By.cssSelector("header.topbar a.brand");
    private static final By UPLOAD_SECTION =
            By.xpath("//section[h2[normalize-space()='" + UPLOAD_TITLE + "']]");
    private static final By FILE_INPUT = By.cssSelector("input[type='file']");
    private static final By LIST_SECTION =
            By.xpath("//section[h2[normalize-space()='" + LIST_TITLE + "']]");
    private static final By LIST_TABLE = By.cssSelector("table");
    private static final By LIST_EMPTY_TEXT = By.xpath(".//p[normalize-space()='" + LIST_EMPTY + "']");
    private static final By LIST_ERROR = By.cssSelector("p.error[role='alert']");

    /** What the video list shows once loading has finished. */
    public enum ListState {
        /** A table with at least one video. */
        TABLE,
        /** The "no videos yet" text. */
        EMPTY,
        /** An error message, e.g. the backend is not reachable. */
        ERROR
    }

    private final WebDriver driver;
    private final BrowserConfig config;
    private final WebDriverWait wait;

    /**
     * Creates the page object; does not navigate.
     *
     * @param driver browser session
     * @param config settings with the base URL and wait timeout
     */
    public VideosPage(WebDriver driver, BrowserConfig config) {
        this.driver = driver;
        this.config = config;
        this.wait = new WebDriverWait(driver, config.waitTimeout());
    }

    /**
     * Opens the page and waits until the header is rendered.
     *
     * @return this page
     * @throws org.openqa.selenium.TimeoutException if the header does not appear in time
     */
    public VideosPage open() {
        driver.get(config.url("/"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(BRAND));
        return this;
    }

    /**
     * Returns the application title from the header.
     *
     * @return visible text of the header link
     */
    public String brandText() {
        return driver.findElement(BRAND).getText().trim();
    }

    /**
     * Checks that the upload form with its file input is on the page.
     *
     * @return {@code true} if the form section is visible and has a file input
     */
    public boolean isUploadFormShown() {
        WebElement section = wait.until(ExpectedConditions.visibilityOfElementLocated(UPLOAD_SECTION));
        return !section.findElements(FILE_INPUT).isEmpty();
    }

    /**
     * Waits until the video list stops loading and reports what it shows.
     *
     * @return table, empty text or error
     * @throws org.openqa.selenium.TimeoutException if the list is still loading after the wait timeout
     */
    public ListState waitForList() {
        WebElement section = wait.until(ExpectedConditions.visibilityOfElementLocated(LIST_SECTION));
        return wait.until(d -> {
            if (!section.findElements(LIST_ERROR).isEmpty()) {
                return ListState.ERROR;
            }
            if (!section.findElements(LIST_TABLE).isEmpty()) {
                return ListState.TABLE;
            }
            if (!section.findElements(LIST_EMPTY_TEXT).isEmpty()) {
                return ListState.EMPTY;
            }
            return null;
        });
    }
}
