package kg.safety.monitoring.entity;

import static kg.safety.monitoring.entity.VideoJobStatus.DONE;
import static kg.safety.monitoring.entity.VideoJobStatus.FAILED;
import static kg.safety.monitoring.entity.VideoJobStatus.PROCESSING;
import static kg.safety.monitoring.entity.VideoJobStatus.QUEUED;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * FR-01: status goes only forward, queued -> processing -> done | failed.
 */
class VideoJobStatusTest {

    @Test
    void forwardTransitionsAreAllowed() {
        assertThat(QUEUED.canMoveTo(PROCESSING)).isTrue();
        assertThat(PROCESSING.canMoveTo(DONE)).isTrue();
        assertThat(PROCESSING.canMoveTo(FAILED)).isTrue();
        assertThat(QUEUED.canMoveTo(DONE)).isTrue();
    }

    @Test
    void lateOrRepeatedEventsAreIgnored() {
        assertThat(DONE.canMoveTo(PROCESSING)).isFalse();
        assertThat(DONE.canMoveTo(FAILED)).isFalse();
        assertThat(FAILED.canMoveTo(DONE)).isFalse();
        assertThat(PROCESSING.canMoveTo(QUEUED)).isFalse();
        assertThat(QUEUED.canMoveTo(QUEUED)).isFalse();
    }
}
