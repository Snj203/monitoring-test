package kg.safety.monitoring.e2e.driver;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.Map;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;

/**
 * Creates Chrome WebDriver sessions from {@link BrowserConfig}.
 *
 * <p>With {@code browser.remote-url} set (the e2e stack points it to
 * {@code selenium/standalone-chrome}) the session is a {@link RemoteWebDriver}; files for
 * upload are sent to the browser container by {@link LocalFileDetector}. Without it a local
 * Chrome starts, and Selenium Manager finds the browser and a matching chromedriver unless
 * {@code browser.binary} and {@code browser.driver} are set.
 */
public final class DriverFactory {

    /** Utility class. */
    private DriverFactory() {
    }

    /**
     * Builds the browser options: headless mode, window size, extra switches and
     * collection of the browser console log for failure snapshots.
     *
     * @param config browser settings
     * @return options for a local or remote Chrome
     */
    public static ChromeOptions options(BrowserConfig config) {
        ChromeOptions options = new ChromeOptions();
        if (config.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=" + config.windowWidth() + "," + config.windowHeight());
        options.addArguments(config.args());
        config.binary().ifPresent(options::setBinary);
        options.setCapability("goog:loggingPrefs", Map.of(LogType.BROWSER, "ALL"));
        return options;
    }

    /**
     * Starts a new browser session.
     *
     * @param config browser settings
     * @return a started driver; the caller must call {@link WebDriver#quit()}
     * @throws org.openqa.selenium.SessionNotCreatedException if the browser cannot start
     * @throws IllegalStateException                           if {@code browser.remote-url} is not a valid URL
     */
    public static WebDriver create(BrowserConfig config) {
        WebDriver driver = config.remoteUrl().isPresent() ? remote(config) : local(config);
        try {
            driver.manage().timeouts().pageLoadTimeout(config.pageLoadTimeout());
            return driver;
        } catch (RuntimeException e) {
            driver.quit();
            throw e;
        }
    }

    /**
     * Opens a session on Selenium Grid / standalone-chrome.
     *
     * @param config browser settings with {@code remoteUrl}
     * @return remote driver that uploads local files to the browser container
     */
    private static WebDriver remote(BrowserConfig config) {
        String url = config.remoteUrl().orElseThrow();
        RemoteWebDriver driver;
        try {
            driver = new RemoteWebDriver(URI.create(url).toURL(), options(config));
        } catch (MalformedURLException | IllegalArgumentException e) {
            throw new IllegalStateException("browser.remote-url is not a valid URL: " + url, e);
        }
        driver.setFileDetector(new LocalFileDetector());
        return driver;
    }

    /**
     * Starts Chrome on this machine.
     *
     * @param config browser settings
     * @return local driver
     */
    private static WebDriver local(BrowserConfig config) {
        ChromeDriverService.Builder service = new ChromeDriverService.Builder();
        config.driver().ifPresent(path -> service.usingDriverExecutable(new File(path)));
        return new ChromeDriver(service.build(), options(config));
    }
}
