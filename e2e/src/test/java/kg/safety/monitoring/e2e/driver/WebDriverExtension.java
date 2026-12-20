package kg.safety.monitoring.e2e.driver;

import kg.safety.monitoring.e2e.config.BrowserConfig;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.openqa.selenium.WebDriver;

/**
 * JUnit extension that gives each test its own browser, snapshots it on failure and always closes it.
 *
 * <p>Test and lifecycle methods get {@link WebDriver} and {@link BrowserConfig} as
 * parameters. The browser starts on first use in a test and is closed:
 * <ol>
 *   <li>in {@link #afterEach}, after the test and its {@code @AfterEach} methods;</li>
 *   <li>by JUnit when the test's extension store is closed, which also happens when
 *       a {@code @BeforeEach} method or another extension fails;</li>
 *   <li>by the JVM shutdown hook of {@link DriverSession} if the run is interrupted.</li>
 * </ol>
 *
 * <p>When the test or one of its {@code @BeforeEach}/{@code @AfterEach} methods throws,
 * {@link FailureSnapshot} saves the browser state right away, before anything else changes
 * the page, and the error is rethrown unchanged.
 */
public class WebDriverExtension implements ParameterResolver, AfterEachCallback,
        TestExecutionExceptionHandler, LifecycleMethodExecutionExceptionHandler {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(WebDriverExtension.class);
    private static final String CONFIG_KEY = "config";
    private static final String SESSION_KEY = "session";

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
     * Snapshots the browser when the test method fails.
     *
     * @param context   current test context
     * @param throwable error of the test
     * @throws Throwable the same error, always
     */
    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        snapshot(context, "test", throwable);
        throw throwable;
    }

    /**
     * Snapshots the browser when a {@code @BeforeEach} method fails.
     *
     * @param context   current test context
     * @param throwable error of the method
     * @throws Throwable the same error, always
     */
    @Override
    public void handleBeforeEachMethodExecutionException(ExtensionContext context, Throwable throwable)
            throws Throwable {
        snapshot(context, "@BeforeEach", throwable);
        throw throwable;
    }

    /**
     * Snapshots the browser when an {@code @AfterEach} method fails.
     *
     * @param context   current test context
     * @param throwable error of the method
     * @throws Throwable the same error, always
     */
    @Override
    public void handleAfterEachMethodExecutionException(ExtensionContext context, Throwable throwable)
            throws Throwable {
        snapshot(context, "@AfterEach", throwable);
        throw throwable;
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
     * Saves a failure snapshot if this test has an open browser.
     *
     * @param context failed test context
     * @param phase   where it failed
     * @param failure the error
     */
    private static void snapshot(ExtensionContext context, String phase, Throwable failure) {
        DriverSession session = context.getStore(NAMESPACE).get(SESSION_KEY, DriverSession.class);
        if (session == null) {
            return;
        }
        String name = context.getRequiredTestClass().getSimpleName() + "_"
                + context.getRequiredTestMethod().getName();
        FailureSnapshot.save(session.driver(), name, phase, failure);
    }
}
