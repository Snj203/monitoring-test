package kg.safety.monitoring.entity;

/**
 * Processing status of an uploaded video: {@code QUEUED -> PROCESSING -> DONE | FAILED}.
 */
public enum VideoJobStatus {
    /** Stored and sent to the CV service, not picked up yet. */
    QUEUED,
    /** The CV service is processing the video. */
    PROCESSING,
    /** Processing finished, results are available. */
    DONE,
    /** Processing failed; see the error message. */
    FAILED;

    /**
     * Checks whether the job may move from this status to {@code next}.
     * Events can arrive late or twice, so moving backwards or leaving a final status is not allowed.
     *
     * @param next status from an incoming event
     * @return {@code true} if the transition is allowed
     */
    public boolean canMoveTo(VideoJobStatus next) {
        return switch (this) {
            case QUEUED -> next != QUEUED;
            case PROCESSING -> next == DONE || next == FAILED;
            case DONE, FAILED -> false;
        };
    }
}
