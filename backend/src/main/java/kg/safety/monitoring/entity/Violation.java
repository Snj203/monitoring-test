package kg.safety.monitoring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A violation found in an uploaded video: a missing item during a time interval (FR-02, FR-03).
 * The box is normalized to 0..1 of the frame size and belongs to the snapshot frame.
 */
@Entity
@Table(name = "violation")
public class Violation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private VideoJob job;

    @Column(name = "item_type", nullable = false)
    private String itemType;

    @Column(name = "start_sec", nullable = false)
    private double startSec;

    @Column(name = "end_sec", nullable = false)
    private double endSec;

    @Column(nullable = false)
    private float confidence;

    @Column(name = "box_x1", nullable = false)
    private float boxX1;

    @Column(name = "box_y1", nullable = false)
    private float boxY1;

    @Column(name = "box_x2", nullable = false)
    private float boxX2;

    @Column(name = "box_y2", nullable = false)
    private float boxY2;

    @Column(name = "snapshot_key")
    private String snapshotKey;

    /** Required by JPA. */
    protected Violation() {
    }

    /**
     * Creates a violation.
     *
     * @param itemType    violation type, e.g. {@code NO_HARDHAT}
     * @param startSec    first second the violation is seen
     * @param endSec      last second the violation is seen
     * @param confidence  detector confidence on the snapshot frame
     * @param box         normalized box {@code [x1, y1, x2, y2]}
     * @param snapshotKey key of the snapshot image in object storage, may be {@code null}
     */
    public Violation(String itemType, double startSec, double endSec, float confidence, float[] box,
                     String snapshotKey) {
        this.itemType = itemType;
        this.startSec = startSec;
        this.endSec = endSec;
        this.confidence = confidence;
        this.boxX1 = box[0];
        this.boxY1 = box[1];
        this.boxX2 = box[2];
        this.boxY2 = box[3];
        this.snapshotKey = snapshotKey;
    }

    void setJob(VideoJob job) {
        this.job = job;
    }

    public Long getId() {
        return id;
    }

    public String getItemType() {
        return itemType;
    }

    public double getStartSec() {
        return startSec;
    }

    public double getEndSec() {
        return endSec;
    }

    public float getConfidence() {
        return confidence;
    }

    /**
     * @return normalized box {@code [x1, y1, x2, y2]}
     */
    public float[] getBox() {
        return new float[] {boxX1, boxY1, boxX2, boxY2};
    }

    public String getSnapshotKey() {
        return snapshotKey;
    }
}
