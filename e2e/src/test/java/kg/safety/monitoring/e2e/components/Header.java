package kg.safety.monitoring.e2e.components;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import kg.safety.monitoring.e2e.pages.UiText;
import kg.safety.monitoring.e2e.pages.VideosPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Top bar of every page: application title and navigation.
 */
public class Header {

    private static final By BRAND = By.cssSelector("header.topbar a.brand");
    private static final By NAV_VIDEOS =
            By.xpath("//header[contains(@class,'topbar')]//nav//a[normalize-space()='" + UiText.NAV_VIDEOS + "']");

    private final WebDriver driver;
    private final BrowserConfig config;
    private final WebDriverWait wait;

    /**
     * Creates the component.
     *
     * @param driver browser session
     * @param config settings for the pages it leads to
     */
    public Header(WebDriver driver, BrowserConfig config) {
        this.driver = driver;
        this.config = config;
        this.wait = new WebDriverWait(driver, config.waitTimeout());
    }

    /**
     * Waits for the header to be rendered.
     *
     * @throws org.openqa.selenium.TimeoutException if it does not appear in time
     */
    public void waitShown() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(BRAND));
    }

    /**
     * Returns the application title.
     *
     * @return visible text of the title link
     */
    public String brandText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(BRAND)).getText().trim();
    }

    /**
     * Clicks the "Видео" navigation link.
     *
     * @return the main page, once its content is shown
     */
    public VideosPage goToVideos() {
        wait.until(ExpectedConditions.elementToBeClickable(NAV_VIDEOS)).click();
        return new VideosPage(driver, config).waitShown();
    }
}
