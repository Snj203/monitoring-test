package kg.safety.monitoring.e2e.pages;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Result page of one video: name, status, player with boxes and violations (FR-03).
 */
public class VideoResultPage extends BasePage {

    private static final Pattern RESULT_PATH = Pattern.compile("^/videos/([0-9a-fA-F-]{36})$");
    private static final Set<String> FINAL_STATUSES = Set.of(UiText.STATUS_DONE, UiText.STATUS_FAILED);

    private static final By TITLE = By.cssSelector(".page-head h2");
    private static final By STATUS = By.cssSelector(".page-head .badge");
    private static final By ERROR = By.cssSelector("p.error[role='alert']");
    private static final By BACK = By.xpath("//a[normalize-space()='" + UiText.BACK + "']");
    private static final By VIDEO = By.cssSelector(".player video");
    private static final By BOXES_TOGGLE = By.cssSelector("label.toggle input[type='checkbox']");
    private static final By VIOLATIONS_HEADING =
            By.xpath("//section//h3[starts-with(normalize-space(),'" + UiText.VIOLATIONS_TITLE + "')]");
    private static final By VIOLATIONS_EMPTY =
            By.xpath("//p[normalize-space()='" + UiText.VIOLATIONS_EMPTY + "']");

    /**
     * Creates the page object; does not navigate.
     *
     * @param driver browser session
     * @param config settings with the base URL and timeouts
     */
    public VideoResultPage(WebDriver driver, BrowserConfig config) {
        super(driver, config);
    }

    /**
     * Checks whether a path is a result page.
     *
     * @param path URL path
     * @return {@code true} for {@code /videos/<uuid>}
     */
    public static boolean isResultPath(String path) {
        return RESULT_PATH.matcher(path).matches();
    }

    /**
     * Opens the result page of a job and waits until it is loaded.
     *
     * @param id job id
     * @return this page
     */
    public VideoResultPage open(UUID id) {
        navigate("/videos/" + id);
        return waitLoaded();
    }

    /**
     * Waits until the page shows either the job or an error.
     *
     * @return this page
     * @throws org.openqa.selenium.TimeoutException if it is still loading after the timeout
     */
    public VideoResultPage waitLoaded() {
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(TITLE),
                ExpectedConditions.visibilityOfElementLocated(ERROR)));
        return this;
    }

    /**
     * Reads the job id from the URL.
     *
     * @return id of the shown job
     * @throws IllegalStateException if the URL is not a result page
     */
    public UUID jobId() {
        Matcher m = RESULT_PATH.matcher(currentPath());
        if (!m.matches()) {
            throw new IllegalStateException("Not a result page: " + driver.getCurrentUrl());
        }
        return UUID.fromString(m.group(1));
    }

    /**
     * Returns the file name in the page heading.
     *
     * @return original file name
     */
    public String filename() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(TITLE)).getText().trim();
    }

    /**
     * Returns the status label.
     *
     * @return label such as {@code В очереди} or {@code Готово}
     */
    public String status() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(STATUS)).getText().trim();
    }

    /**
     * Waits until processing ends. The page polls the backend by itself.
     *
     * @return {@code Готово} or {@code Ошибка}
     * @throws org.openqa.selenium.TimeoutException if processing takes longer than
     *                                              {@code processing-timeout-sec}
     */
    public String waitForFinalStatus() {
        return waitFor(config.processingTimeout()).until(d -> {
            List<WebElement> badge = d.findElements(STATUS);
            String text = badge.isEmpty() ? "" : badge.get(0).getText().trim();
            return FINAL_STATUSES.contains(text) ? text : null;
        });
    }

    /**
     * Returns the error message of the page.
     *
     * @return error text
     * @throws org.openqa.selenium.TimeoutException if no error is shown
     */
    public String errorText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ERROR)).getText().trim();
    }

    /**
     * Clicks "← Все видео".
     *
     * @return the main page, once rendered
     */
    public VideosPage back() {
        wait.until(ExpectedConditions.elementToBeClickable(BACK)).click();
        return new VideosPage(driver, config).waitShown();
    }

    /**
     * Returns the source of the player.
     *
     * @return playback URL of the video element
     */
    public String videoSrc() {
        return wait.until(ExpectedConditions.presenceOfElementLocated(VIDEO)).getAttribute("src");
    }

    /**
     * Tells whether boxes are drawn over the video.
     *
     * @return state of the "Показывать рамки" checkbox
     */
    public boolean boxesShown() {
        return wait.until(ExpectedConditions.presenceOfElementLocated(BOXES_TOGGLE)).isSelected();
    }

    /**
     * Clicks the "Показывать рамки" checkbox.
     *
     * @return this page
     */
    public VideoResultPage toggleBoxes() {
        wait.until(ExpectedConditions.elementToBeClickable(BOXES_TOGGLE)).click();
        return this;
    }

    /**
     * Returns the heading of the violations card, shown when processing is done.
     *
     * @return text like {@code Нарушения (0)}
     */
    public String violationsHeading() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(VIOLATIONS_HEADING)).getText().trim();
    }

    /**
     * Checks for the "no violations" text.
     *
     * @return {@code true} if it is shown
     */
    public boolean noViolationsShown() {
        return !driver.findElements(VIOLATIONS_EMPTY).isEmpty();
    }
}
