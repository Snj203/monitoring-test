package kg.safety.monitoring.e2e.components;

import java.nio.file.Path;
import java.util.List;

import kg.safety.monitoring.e2e.pages.UiText;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Upload card of the main page: file picker, progress bar and error message (FR-01).
 */
public class UploadForm {

    private static final By ROOT = By.xpath("//section[h2[normalize-space()='" + UiText.UPLOAD_TITLE + "']]");
    private static final By FILE_INPUT = By.cssSelector("input[type='file']");
    private static final By ERROR = By.cssSelector("p.error[role='alert']");

    private final WebDriverWait wait;

    /**
     * Creates the component.
     *
     * @param wait default wait of the page
     */
    public UploadForm(WebDriverWait wait) {
        this.wait = wait;
    }

    /**
     * Checks that the card and its file input are on the page.
     *
     * @return {@code true} if the card is visible and has a file input
     */
    public boolean isShown() {
        return !root().findElements(FILE_INPUT).isEmpty();
    }

    /**
     * Picks a file, as if chosen in the file dialog. The input is hidden, but Chrome accepts
     * {@code sendKeys} on file inputs; with a remote browser the file is copied to it first.
     *
     * @param file absolute path of the file on the machine running the tests
     */
    public void choose(Path file) {
        root().findElement(FILE_INPUT).sendKeys(file.toAbsolutePath().toString());
    }

    /**
     * Waits for the error message of the card.
     *
     * @return the error text
     * @throws org.openqa.selenium.TimeoutException if no error appears in time
     */
    public String waitForError() {
        WebElement root = root();
        return wait.until(d -> {
            List<WebElement> errors = root.findElements(ERROR);
            return errors.isEmpty() ? null : errors.get(0).getText().trim();
        });
    }

    /**
     * Finds the card.
     *
     * @return the card element, once visible
     */
    private WebElement root() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(ROOT));
    }
}
