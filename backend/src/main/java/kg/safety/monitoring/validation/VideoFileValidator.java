package kg.safety.monitoring.validation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import kg.safety.monitoring.exception.InvalidVideoException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Checks that an upload is an MP4, MOV or AVI file by its extension and its first bytes (FR-01).
 * The real decoding check happens in the CV service; this one rejects obvious mistakes early.
 */
@Component
public class VideoFileValidator {

    /** Accepted extensions. */
    public static final Set<String> EXTENSIONS = Set.of("mp4", "mov", "avi");

    /** First atoms that may start an ISO BMFF (MP4) or QuickTime (MOV) file. */
    private static final Set<String> MP4_ATOMS = Set.of("ftyp", "moov", "mdat", "wide", "free", "skip");

    private static final int HEADER_SIZE = 12;

    /**
     * Validates the file and returns its normalized extension.
     *
     * @param file uploaded file
     * @return lower-case extension: {@code mp4}, {@code mov} or {@code avi}
     * @throws InvalidVideoException if the file is empty, has another extension or its content does not match
     */
    public String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidVideoException("File is empty.");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!EXTENSIONS.contains(extension)) {
            throw new InvalidVideoException("Unsupported format. Upload an MP4, MOV or AVI video.");
        }
        byte[] header = readHeader(file);
        boolean matches = "avi".equals(extension) ? isAvi(header) : isMp4OrMov(header);
        if (!matches) {
            throw new InvalidVideoException("File content is not a valid " + extension.toUpperCase(Locale.ROOT)
                    + " video.");
        }
        return extension;
    }

    /**
     * @param filename original file name, may be {@code null}
     * @return lower-case extension without the dot, or an empty string
     */
    static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * @param file uploaded file
     * @return up to the first 12 bytes
     * @throws InvalidVideoException if the file cannot be read
     */
    private static byte[] readHeader(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(HEADER_SIZE);
        } catch (IOException e) {
            throw new InvalidVideoException("File could not be read.");
        }
    }

    /**
     * @param h file header
     * @return {@code true} for a RIFF AVI header
     */
    private static boolean isAvi(byte[] h) {
        return h.length >= HEADER_SIZE && ascii(h, 0, 4).equals("RIFF") && ascii(h, 8, 4).equals("AVI ");
    }

    /**
     * @param h file header
     * @return {@code true} if the first box type is a known MP4/QuickTime atom
     */
    private static boolean isMp4OrMov(byte[] h) {
        return h.length >= 8 && MP4_ATOMS.contains(ascii(h, 4, 4));
    }

    /**
     * @param bytes  source bytes
     * @param offset start index
     * @param length number of bytes
     * @return bytes decoded as US-ASCII
     */
    private static String ascii(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, StandardCharsets.US_ASCII);
    }
}
