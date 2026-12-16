package kg.safety.monitoring.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import kg.safety.monitoring.exception.InvalidVideoException;
import kg.safety.monitoring.testutil.VideoBytes;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/**
 * FR-01: a file in the wrong format is rejected with a clear error.
 */
class VideoFileValidatorTest {

    private final VideoFileValidator validator = new VideoFileValidator();

    @Test
    void acceptsMp4MovAndAvi() {
        assertThat(validator.validate(file("a.mp4", VideoBytes.mp4()))).isEqualTo("mp4");
        assertThat(validator.validate(file("b.MOV", VideoBytes.mp4()))).isEqualTo("mov");
        assertThat(validator.validate(file("c.avi", VideoBytes.avi()))).isEqualTo("avi");
    }

    @Test
    void rejectsOtherExtension() {
        assertThatThrownBy(() -> validator.validate(file("notes.txt", "hello".getBytes())))
                .isInstanceOf(InvalidVideoException.class)
                .hasMessageContaining("MP4, MOV or AVI");
    }

    @Test
    void rejectsRenamedFile() {
        assertThatThrownBy(() -> validator.validate(file("fake.mp4", "this is text, not video".getBytes())))
                .isInstanceOf(InvalidVideoException.class)
                .hasMessageContaining("not a valid MP4");
    }

    @Test
    void rejectsAviWithMp4Content() {
        assertThatThrownBy(() -> validator.validate(file("x.avi", VideoBytes.mp4())))
                .isInstanceOf(InvalidVideoException.class);
    }

    @Test
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> validator.validate(file("empty.mp4", new byte[0])))
                .isInstanceOf(InvalidVideoException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void rejectsFileWithoutExtension() {
        assertThatThrownBy(() -> validator.validate(file("video", VideoBytes.mp4())))
                .isInstanceOf(InvalidVideoException.class);
    }

    private static MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("file", name, "application/octet-stream", content);
    }
}
