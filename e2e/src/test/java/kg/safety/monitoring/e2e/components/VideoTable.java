package kg.safety.monitoring.e2e.components;

import java.util.List;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import kg.safety.monitoring.e2e.pages.UiText;
import kg.safety.monitoring.e2e.pages.VideoResultPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * List of uploaded videos on the main page (FR-01).
 *
 * <p>Tests look up only their own rows by file name: other tests may add rows at the same
 * time, so the total number of rows is never checked.
 */
public class VideoTable {

    private static final By ROOT = By.xpath("//section[h2[normalize-space()='" + UiText.VIDEOS_TITLE + "']]");
    private static final By TABLE = By.cssSelector("table");
    private static final By EMPTY = By.xpath(".//p[normalize-space()='" + UiText.VIDEOS_EMPTY + "']");
    private static final By ERROR = By.cssSelector("p.error[role='alert']");

    /** What the list shows once loading has finished. */
    public enum State {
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
     * Creates the component.
     *
     * @param driver browser session
     * @param config settings for the pages it leads to
     * @param wait   default wait of the page
     */
    public VideoTable(WebDriver driver, BrowserConfig config, WebDriverWait wait) {
        this.driver = driver;
        this.config = config;
        this.wait = wait;
    }

    /**
     * Waits until the list stops loading and reports what it shows.
     *
     * @return table, empty text or error
     * @throws org.openqa.selenium.TimeoutException if the list is still loading after the timeout
     */
    public State waitLoaded() {
        WebElement root = root();
        return wait.until(d -> {
            if (!root.findElements(ERROR).isEmpty()) {
                return State.ERROR;
            }
            if (!root.findElements(TABLE).isEmpty()) {
                return State.TABLE;
            }
            if (!root.findElements(EMPTY).isEmpty()) {
                return State.EMPTY;
            }
            return null;
        });
    }

    /**
     * Waits for the row of a file to appear.
     *
     * @param filename original file name shown as the link text
     * @return the row
     * @throws org.openqa.selenium.TimeoutException if the row does not appear in time
     */
    public Row waitForRow(String filename) {
        Row row = new Row(filename);
        wait.until(ExpectedConditions.visibilityOfElementLocated(row.locator));
        return row;
    }

    /**
     * Finds the list card.
     *
     * @return the card element, once visible
     */
    private WebElement root() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ROOT));
    }

    /**
     * One row of the list. Cells are looked up on every call, because the list re-renders
     * while statuses change.
     */
    public final class Row {

        private final String filename;
        private final By locator;

        /**
         * Creates the row handle.
         *
         * @param filename file name in the first column
         */
        private Row(String filename) {
            this.filename = filename;
            this.locator = By.xpath("//section[h2[normalize-space()='" + UiText.VIDEOS_TITLE + "']]"
                    + "//tbody/tr[td[1]/a[normalize-space()='" + filename + "']]");
        }

        /**
         * Returns the size column.
         *
         * @return text like {@code 0.0 MB}
         */
        public String size() {
            return cell(1);
        }

        /**
         * Returns the status column.
         *
         * @return status label, e.g. {@code В очереди}
         */
        public String status() {
            return cell(2);
        }

        /**
         * Clicks the file name.
         *
         * @return the result page of this video, once loaded
         */
        public VideoResultPage open() {
            wait.until(ExpectedConditions.elementToBeClickable(
                    driver.findElement(locator).findElement(By.cssSelector("td a")))).click();
            return new VideoResultPage(driver, config).waitLoaded();
        }

        /**
         * Reads one cell.
         *
         * @param index zero-based column index
         * @return the cell text
         */
        private String cell(int index) {
            List<WebElement> cells = wait.until(ExpectedConditions.visibilityOfElementLocated(locator))
                    .findElements(By.tagName("td"));
            return cells.get(index).getText().trim();
        }

        /**
         * Returns the file name of this row.
         *
         * @return original file name
         */
        public String filename() {
            return filename;
        }
    }
}
