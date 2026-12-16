package kg.safety.monitoring.testutil;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Minimal file headers that pass the upload format check. They are not playable videos.
 */
public final class VideoBytes {

    private VideoBytes() {
    }

    /**
     * @return bytes starting with an ISO BMFF {@code ftyp} box
     */
    public static byte[] mp4() {
        return withHeader(new byte[] {0, 0, 0, 0x18}, "ftypmp42");
    }

    /**
     * @return bytes starting with a RIFF AVI header
     */
    public static byte[] avi() {
        byte[] b = withHeader(new byte[0], "RIFF\0\0\0\0AVI ");
        return b;
    }

    private static byte[] withHeader(byte[] prefix, String ascii) {
        byte[] text = ascii.getBytes(StandardCharsets.US_ASCII);
        byte[] out = Arrays.copyOf(prefix, 64);
        System.arraycopy(text, 0, out, prefix.length, text.length);
        return out;
    }
}
