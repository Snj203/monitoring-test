package kg.safety.monitoring.e2e.driver;

import java.io.File;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Creates Chrome/Chromium WebDriver sessions from {@link BrowserConfig}.
 *
 * <p>When {@code browser.driver} is set (the Docker image sets the Debian chromedriver),
 * that executable is used and Selenium Manager is not called. When it is empty,
 * Selenium Manager finds the browser and a matching driver.
 */
public final class DriverFactory {

    /** Utility class. */
    private DriverFactory() {
    }

    /**
     * Builds the browser options: headless mode, window size and extra switches.
     *
     * @param config browser settings
     * @return options for {@link ChromeDriver}
     */
    public static ChromeOptions options(BrowserConfig config) {
        ChromeOptions options = new ChromeOptions();
        if (config.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=" + config.windowWidth() + "," + config.windowHeight());
        options.addArguments(config.args());
        config.binary().ifPresent(options::setBinary);
        return options;
    }

    /**
     * Starts a new browser session.
     *
     * @param config browser settings
     * @return a started driver; the caller must call {@link WebDriver#quit()}
     * @throws org.openqa.selenium.SessionNotCreatedException if the browser cannot start
     */
    public static WebDriver create(BrowserConfig config) {
        ChromeDriverService.Builder service = new ChromeDriverService.Builder();
        config.driver().ifPresent(path -> service.usingDriverExecutable(new File(path)));
        WebDriver driver = new ChromeDriver(service.build(), options(config));
        try {
            driver.manage().timeouts().pageLoadTimeout(config.pageLoadTimeout());
            return driver;
        } catch (RuntimeException e) {
            driver.quit();
            throw e;
        }
    }
}
