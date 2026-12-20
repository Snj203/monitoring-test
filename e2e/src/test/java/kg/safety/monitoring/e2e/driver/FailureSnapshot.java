package kg.safety.monitoring.e2e.driver;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntries;
import org.openqa.selenium.logging.LogType;

/**
 * Saves the browser state at the moment a test fails.
 *
 * <p>Writes into {@code target/failures/<Class>_<method>_<time>/}:
 * <ul>
 *   <li>{@code screenshot.png} — the visible page;</li>
 *   <li>{@code page.html} — the current DOM;</li>
 *   <li>{@code console.log} — the browser console;</li>
 *   <li>{@code info.txt} — test name, URL, page title, time and stack trace.</li>
 * </ul>
 * Each file is written on its own: if one cannot be taken (for example the browser crashed),
 * the others are still saved. Nothing here throws, so the original failure stays the result.
 */
public final class FailureSnapshot {

    private static final Logger LOG = Logger.getLogger(FailureSnapshot.class.getName());
    private static final Path ROOT = Path.of("target", "failures");
    private static final DateTimeFormatter DIR_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    /** Utility class. */
    private FailureSnapshot() {
    }

    /**
     * Saves all parts of the snapshot.
     *
     * @param driver   browser of the failed test
     * @param testName class and method, used for the folder name
     * @param phase    where it failed: {@code test}, {@code @BeforeEach} or {@code @AfterEach}
     * @param failure  the error of the test
     * @return folder with the files, or {@code null} if the folder cannot be created
     */
    public static Path save(WebDriver driver, String testName, String phase, Throwable failure) {
        Path dir = ROOT.resolve(testName + "_" + LocalDateTime.now().format(DIR_TIME));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Cannot create " + dir, e);
            return null;
        }
        String url = attempt("URL", driver::getCurrentUrl);
        String title = attempt("title", driver::getTitle);
        write(dir.resolve("info.txt"), () -> info(testName, phase, url, title, failure));
        copyScreenshot(driver, dir.resolve("screenshot.png"));
        write(dir.resolve("page.html"), driver::getPageSource);
        write(dir.resolve("console.log"), () -> console(driver));
        LOG.info("Failure snapshot of " + testName + ": " + dir.toAbsolutePath());
        return dir;
    }

    /** Source of text that may fail with a WebDriver error. */
    @FunctionalInterface
    private interface TextSource {

        /**
         * Produces the text.
         *
         * @return the text to write
         */
        String get();
    }

    /**
     * Writes a text file; a failure is logged and skipped.
     *
     * @param file   target file
     * @param source produces the content
     */
    private static void write(Path file, TextSource source) {
        try {
            Files.writeString(file, source.get(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Cannot save " + file.getFileName(), e);
        }
    }

    /**
     * Reads one value for {@code info.txt}.
     *
     * @param what   name of the value, for the placeholder
     * @param source produces the value
     * @return the value, or a placeholder if it cannot be read
     */
    private static String attempt(String what, TextSource source) {
        try {
            return source.get();
        } catch (RuntimeException e) {
            return "<" + what + " unavailable: " + e.getClass().getSimpleName() + ">";
        }
    }

    /**
     * Saves a PNG of the page; a failure is logged and skipped.
     *
     * @param driver browser
     * @param file   target file
     */
    private static void copyScreenshot(WebDriver driver, Path file) {
        try {
            Path png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(png, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Cannot save screenshot", e);
        }
    }

    /**
     * Formats the browser console entries, one per line.
     *
     * @param driver browser started with {@code goog:loggingPrefs}
     * @return log lines: time, level, message
     */
    private static String console(WebDriver driver) {
        LogEntries entries = driver.manage().logs().get(LogType.BROWSER);
        String lines = entries.getAll().stream()
                .map(e -> Instant.ofEpochMilli(e.getTimestamp()) + " " + e.getLevel() + " " + e.getMessage())
                .collect(Collectors.joining(System.lineSeparator()));
        return lines.isEmpty() ? "(console is empty)" + System.lineSeparator() : lines + System.lineSeparator();
    }

    /**
     * Builds the text of {@code info.txt}.
     *
     * @param testName class and method
     * @param phase    where it failed
     * @param url      page URL at the failure
     * @param title    page title at the failure
     * @param failure  the error
     * @return the report text
     */
    private static String info(String testName, String phase, String url, String title, Throwable failure) {
        StringWriter trace = new StringWriter();
        failure.printStackTrace(new PrintWriter(trace));
        return "test:  " + testName + System.lineSeparator()
                + "phase: " + phase + System.lineSeparator()
                + "time:  " + Instant.now() + System.lineSeparator()
                + "url:   " + url + System.lineSeparator()
                + "title: " + title + System.lineSeparator()
                + System.lineSeparator() + trace;
    }
}
