package kg.safety.monitoring.e2e.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;

/**
 * Browser and target settings for the e2e tests.
 *
 * <p>Values come from {@code browser.properties} on the classpath. Each key can be
 * overridden by a JVM system property with the same name or by an environment variable
 * (upper case, dots and dashes replaced by underscores). System properties win over
 * environment variables, which win over the file.
 *
 * @param baseUrl           address of the UI as the browser sees it, without a trailing slash
 * @param apiUrl            address of the REST API for test data, without a trailing slash
 * @param remoteUrl         Selenium Grid address; empty means a local Chrome
 * @param headless          run the browser without a window
 * @param windowWidth       browser window width in pixels
 * @param windowHeight      browser window height in pixels
 * @param pageLoadTimeout   how long a page load may take
 * @param waitTimeout       default timeout of explicit waits
 * @param processingTimeout how long the CV service may take for a test video
 * @param args              extra browser command-line switches
 * @param binary            browser executable; empty means the default Chrome found by Selenium Manager
 * @param driver            chromedriver executable; empty means Selenium Manager resolves it
 */
public record BrowserConfig(
        String baseUrl,
        String apiUrl,
        Optional<String> remoteUrl,
        boolean headless,
        int windowWidth,
        int windowHeight,
        Duration pageLoadTimeout,
        Duration waitTimeout,
        Duration processingTimeout,
        List<String> args,
        Optional<String> binary,
        Optional<String> driver) {

    /** Classpath location of the settings file. */
    public static final String RESOURCE = "browser.properties";

    /**
     * Loads the settings from {@link #RESOURCE}, system properties and the environment.
     *
     * @return the resolved settings
     * @throws IllegalStateException if the file is missing, a required key is empty
     *                               or a number cannot be parsed
     */
    public static BrowserConfig load() {
        Properties file = readFile();
        Source source = key -> resolve(key, file);
        String baseUrl = stripTrailingSlash(required(source, "base.url"));
        return new BrowserConfig(
                baseUrl,
                optional(source.get("api.url")).map(BrowserConfig::stripTrailingSlash).orElse(baseUrl),
                optional(source.get("browser.remote-url")),
                Boolean.parseBoolean(required(source, "browser.headless")),
                intValue(source, "browser.window.width"),
                intValue(source, "browser.window.height"),
                Duration.ofSeconds(intValue(source, "browser.page-load-timeout-sec")),
                Duration.ofSeconds(intValue(source, "browser.wait-timeout-sec")),
                Duration.ofSeconds(intValue(source, "processing-timeout-sec")),
                list(source.get("browser.args")),
                optional(source.get("browser.binary")),
                optional(source.get("browser.driver")));
    }

    /**
     * Builds a full URL from a path of the UI.
     *
     * @param path path starting with {@code /}
     * @return base URL followed by the path
     */
    public String url(String path) {
        return baseUrl + path;
    }

    /**
     * Builds a full URL of the REST API.
     *
     * @param path path starting with {@code /api}
     * @return API base URL followed by the path
     */
    public String apiUrl(String path) {
        return apiUrl + path;
    }

    /** Lookup of one setting by key. */
    @FunctionalInterface
    private interface Source {

        /**
         * Returns the value of a key.
         *
         * @param key setting key, e.g. {@code browser.headless}
         * @return the value, or {@code null} if the key is not set anywhere
         */
        String get(String key);
    }

    /**
     * Reads {@link #RESOURCE} from the classpath as UTF-8.
     *
     * @return the file contents
     * @throws IllegalStateException if the file is missing or cannot be read
     */
    private static Properties readFile() {
        try (InputStream in = BrowserConfig.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " not found on the classpath");
            }
            Properties props = new Properties();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + RESOURCE, e);
        }
    }

    /**
     * Finds a value: system property, then environment variable, then the file.
     *
     * @param key  setting key
     * @param file contents of the settings file
     * @return the value, or {@code null} if the key is not set anywhere
     */
    private static String resolve(String key, Properties file) {
        String value = System.getProperty(key);
        if (value == null) {
            value = System.getenv(envName(key));
        }
        if (value == null) {
            value = file.getProperty(key);
        }
        return value == null ? null : value.trim();
    }

    /**
     * Maps a setting key to its environment variable name.
     *
     * @param key setting key, e.g. {@code browser.page-load-timeout-sec}
     * @return variable name, e.g. {@code BROWSER_PAGE_LOAD_TIMEOUT_SEC}
     */
    static String envName(String key) {
        return key.replace('.', '_').replace('-', '_').toUpperCase(Locale.ROOT);
    }

    /**
     * Returns a value that must be present.
     *
     * @param source lookup of settings
     * @param key    setting key
     * @return the non-empty value
     * @throws IllegalStateException if the value is missing or empty
     */
    private static String required(Source source, String key) {
        String value = source.get(key);
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException("Setting " + key + " is not set");
        }
        return value;
    }

    /**
     * Returns a required integer value.
     *
     * @param source lookup of settings
     * @param key    setting key
     * @return the parsed number
     * @throws IllegalStateException if the value is missing or not an integer
     */
    private static int intValue(Source source, String key) {
        String value = required(source, key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Setting " + key + " is not an integer: " + value, e);
        }
    }

    /**
     * Splits a comma-separated value.
     *
     * @param value raw value, may be {@code null}
     * @return non-empty trimmed items, empty list for no value
     */
    private static List<String> list(String value) {
        if (value == null || value.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /**
     * Wraps a value that may be empty.
     *
     * @param value raw value, may be {@code null}
     * @return the value, or empty if it is missing or blank
     */
    private static Optional<String> optional(String value) {
        return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
    }

    /**
     * Removes a trailing slash so paths can be appended with {@code /}.
     *
     * @param url base URL
     * @return the URL without a trailing slash
     */
    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
