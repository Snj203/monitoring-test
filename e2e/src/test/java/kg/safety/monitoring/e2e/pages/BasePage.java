package kg.safety.monitoring.e2e.pages;

import java.net.URI;
import java.time.Duration;

import kg.safety.monitoring.e2e.components.Header;
import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Common part of all pages: browser, settings, waits and the header.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final BrowserConfig config;
    protected final WebDriverWait wait;

    /**
     * Creates the page object; does not navigate.
     *
     * @param driver browser session
     * @param config settings with the base URL and timeouts
     */
    protected BasePage(WebDriver driver, BrowserConfig config) {
        this.driver = driver;
        this.config = config;
        this.wait = new WebDriverWait(driver, config.waitTimeout());
    }

    /**
     * Returns the header shown on every page.
     *
     * @return header component
     */
    public Header header() {
        return new Header(driver, config);
    }

    /**
     * Returns the path of the current URL.
     *
     * @return path such as {@code /videos/<id>}
     */
    public String currentPath() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    /**
     * Opens a path of the UI.
     *
     * @param path path starting with {@code /}
     */
    protected void navigate(String path) {
        driver.get(config.url(path));
    }

    /**
     * Creates a wait with a custom timeout, for slow states such as video processing.
     *
     * @param timeout how long to wait
     * @return a new wait
     */
    protected WebDriverWait waitFor(Duration timeout) {
        return new WebDriverWait(driver, timeout);
    }
}
