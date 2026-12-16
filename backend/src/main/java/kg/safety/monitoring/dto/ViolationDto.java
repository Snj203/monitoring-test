package kg.safety.monitoring.dto;

/**
 * A violation shown in the result list.
 *
 * @param id          violation id
 * @param itemType    violation type, e.g. {@code NO_HARDHAT}
 * @param startSec    first second it is seen; the player jumps here on click
 * @param endSec      last second it is seen
 * @param confidence  detector confidence
 * @param box         normalized box {@code [x1, y1, x2, y2]} on the snapshot frame
 * @param snapshotUrl temporary link to the snapshot image, may be {@code null}
 */
public record ViolationDto(
        Long id,
        String itemType,
        double startSec,
        double endSec,
        float confidence,
        float[] box,
        String snapshotUrl) {
}
