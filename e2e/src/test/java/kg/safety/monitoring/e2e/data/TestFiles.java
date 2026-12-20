package kg.safety.monitoring.e2e.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Creates upload files with unique names, one set per test.
 *
 * <p>The name {@code e2e-<uuid>.<ext>} is how a test finds its own job in the list and in
 * the database, so parallel tests never see each other's data.
 */
public final class TestFiles {

    private static final Path DIR = Path.of("target", "test-files");
    private static final String VIDEO_FIXTURE = "fixtures/tiny.mp4";

    /** Utility class. */
    private TestFiles() {
    }

    /**
     * Copies the 2-second test video (320x240, no people) under a unique name.
     *
     * @return path of the new {@code .mp4} file
     * @throws IllegalStateException if the fixture is missing or the copy fails
     */
    public static Path video() {
        Path target = uniquePath("mp4");
        try (InputStream in = TestFiles.class.getClassLoader().getResourceAsStream(VIDEO_FIXTURE)) {
            if (in == null) {
                throw new IllegalStateException(VIDEO_FIXTURE + " not found on the classpath");
            }
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot copy " + VIDEO_FIXTURE, e);
        }
    }

    /**
     * Creates a text file, which the UI must reject by its extension.
     *
     * @return path of the new {@code .txt} file
     */
    public static Path textFile() {
        return writeText(uniquePath("txt"), "not a video");
    }

    /**
     * Creates a file named {@code .mp4} whose content is text; the browser accepts it,
     * the backend rejects it by its first bytes.
     *
     * @return path of the new fake {@code .mp4} file
     */
    public static Path fakeVideo() {
        return writeText(uniquePath("mp4"), "this is plain text, not an MP4 container");
    }

    /**
     * Returns the file name the backend stores as {@code originalFilename}.
     *
     * @param file test file
     * @return its name without folders
     */
    public static String nameOf(Path file) {
        return file.getFileName().toString();
    }

    /**
     * Builds a unique path in the test-files folder.
     *
     * @param extension file extension without the dot
     * @return path like {@code target/test-files/e2e-<uuid>.mp4}
     * @throws IllegalStateException if the folder cannot be created
     */
    private static Path uniquePath(String extension) {
        try {
            Files.createDirectories(DIR);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create " + DIR, e);
        }
        return DIR.resolve("e2e-" + UUID.randomUUID() + "." + extension).toAbsolutePath();
    }

    /**
     * Writes a small text file.
     *
     * @param file target path
     * @param text content
     * @return the same path
     * @throws IllegalStateException if the file cannot be written
     */
    private static Path writeText(Path file, String text) {
        try {
            return Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot write " + file, e);
        }
    }
}
