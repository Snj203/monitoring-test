package kg.safety.monitoring.e2e.driver;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.openqa.selenium.WebDriver;

/**
 * One browser session that is closed exactly once.
 *
 * <p>{@link #close()} quits the driver and may be called many times. Every open session
 * is also tracked by a JVM shutdown hook, so a run stopped with Ctrl+C or a container
 * stop still quits the browsers that are left.
 */
public final class DriverSession implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(DriverSession.class.getName());

    /** Sessions not closed yet, for the shutdown hook. */
    private static final Set<DriverSession> OPEN = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(DriverSession::closeAll, "webdriver-shutdown"));
    }

    private final WebDriver driver;
    private final AtomicBoolean closed = new AtomicBoolean();

    /**
     * Wraps a started driver and registers it for the shutdown hook.
     *
     * @param driver started driver
     */
    public DriverSession(WebDriver driver) {
        this.driver = driver;
        OPEN.add(this);
    }

    /**
     * Returns the wrapped driver.
     *
     * @return the driver of this session
     * @throws IllegalStateException if the session is already closed
     */
    public WebDriver driver() {
        if (closed.get()) {
            throw new IllegalStateException("WebDriver session is already closed");
        }
        return driver;
    }

    /**
     * Quits the browser. Only the first call does anything; an error from {@code quit()}
     * is logged, not thrown, so it cannot hide the test result.
     */
    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        OPEN.remove(this);
        try {
            driver.quit();
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "WebDriver quit failed", e);
        }
    }

    /** Closes every session still open. Called by the shutdown hook. */
    static void closeAll() {
        for (DriverSession session : OPEN) {
            session.close();
        }
    }
}
