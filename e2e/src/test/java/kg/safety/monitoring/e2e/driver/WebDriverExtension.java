package kg.safety.monitoring.e2e.driver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;
import java.util.logging.Logger;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

/**
 * JUnit extension that gives each test its own browser and always closes it.
 *
 * <p>Test and lifecycle methods get {@link WebDriver} and {@link BrowserConfig} as
 * parameters. The browser starts on first use in a test and is closed:
 * <ol>
 *   <li>in {@link #afterEach}, after the test and its {@code @AfterEach} methods;</li>
 *   <li>by JUnit when the test's extension store is closed, which also happens when
 *       a {@code @BeforeEach} method or another extension fails;</li>
 *   <li>by the JVM shutdown hook of {@link DriverSession} if the run is interrupted.</li>
 * </ol>
 * A failed test leaves a screenshot in {@code target/screenshots/}.
 */
public class WebDriverExtension implements ParameterResolver, AfterTestExecutionCallback, AfterEachCallback {

    private static final Logger LOG = Logger.getLogger(WebDriverExtension.class.getName());
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(WebDriverExtension.class);
    private static final String CONFIG_KEY = "config";
    private static final String SESSION_KEY = "session";
    private static final Path SCREENSHOT_DIR = Path.of("target", "screenshots");

    /**
     * Tells JUnit which parameters this extension provides.
     *
     * @param parameterContext the parameter to resolve
     * @param extensionContext current test context
     * @return {@code true} for {@link WebDriver} and {@link BrowserConfig}
     */
    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        return type == WebDriver.class || type == BrowserConfig.class;
    }

    /**
     * Provides the settings or the test's browser, starting it on first use.
     *
     * @param parameterContext the parameter to resolve
     * @param extensionContext current test context
     * @return the {@link BrowserConfig} or the {@link WebDriver} of this test
     */
    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        if (parameterContext.getParameter().getType() == BrowserConfig.class) {
            return config(extensionContext);
        }
        return session(extensionContext).driver();
    }

    /**
     * Saves a screenshot if the test method failed, while the browser is still open.
     *
     * @param context current test context
     */
    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty()) {
            return;
        }
        DriverSession session = context.getStore(NAMESPACE).get(SESSION_KEY, DriverSession.class);
        if (session != null) {
            saveScreenshot(session, context);
        }
    }

    /**
     * Closes the test's browser, if one was started.
     *
     * @param context current test context
     */
    @Override
    public void afterEach(ExtensionContext context) {
        DriverSession session = context.getStore(NAMESPACE).remove(SESSION_KEY, DriverSession.class);
        if (session != null) {
            session.close();
        }
    }

    /**
     * Returns the settings, loaded once per test run.
     *
     * @param context any test context
     * @return the shared settings
     */
    private static BrowserConfig config(ExtensionContext context) {
        return context.getRoot().getStore(NAMESPACE)
                .computeIfAbsent(CONFIG_KEY, key -> BrowserConfig.load(), BrowserConfig.class);
    }

    /**
     * Returns the browser session of the current test, starting it if needed. The
     * session lives in the test's store, so JUnit closes it when the test ends.
     *
     * @param context current test context
     * @return the session of this test
     */
    private static DriverSession session(ExtensionContext context) {
        BrowserConfig config = config(context);
        return context.getStore(NAMESPACE)
                .computeIfAbsent(SESSION_KEY, key -> new DriverSession(DriverFactory.create(config)),
                        DriverSession.class);
    }

    /**
     * Writes a PNG of the current page. Errors are logged, not thrown.
     *
     * @param session open browser session
     * @param context failed test context, used for the file name
     */
    private static void saveScreenshot(DriverSession session, ExtensionContext context) {
        String name = context.getRequiredTestClass().getSimpleName() + "_"
                + context.getRequiredTestMethod().getName() + ".png";
        try {
            Path source = ((TakesScreenshot) session.driver()).getScreenshotAs(OutputType.FILE).toPath();
            Files.createDirectories(SCREENSHOT_DIR);
            Path target = SCREENSHOT_DIR.resolve(name);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            LOG.info("Screenshot of the failed test: " + target.toAbsolutePath());
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Cannot save screenshot " + name, e);
        }
    }
}
