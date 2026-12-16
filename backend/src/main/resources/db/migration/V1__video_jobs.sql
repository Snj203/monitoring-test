-- FR-01, FR-03: uploaded videos, their processing status and found violations.

CREATE TABLE video_job (
    id                UUID PRIMARY KEY,
    original_filename VARCHAR(255) NOT NULL,
    object_key        VARCHAR(512) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    error_message     TEXT,
    result_key        VARCHAR(512),
    duration_sec      DOUBLE PRECISION,
    fps               DOUBLE PRECISION,
    width             INTEGER,
    height            INTEGER,
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_video_job_created_at ON video_job (created_at DESC);

CREATE TABLE violation (
    id           BIGSERIAL PRIMARY KEY,
    job_id       UUID             NOT NULL REFERENCES video_job (id) ON DELETE CASCADE,
    item_type    VARCHAR(40)      NOT NULL,
    start_sec    DOUBLE PRECISION NOT NULL,
    end_sec      DOUBLE PRECISION NOT NULL,
    confidence   REAL             NOT NULL,
    box_x1       REAL             NOT NULL,
    box_y1       REAL             NOT NULL,
    box_x2       REAL             NOT NULL,
    box_y2       REAL             NOT NULL,
    snapshot_key VARCHAR(512)
);

CREATE INDEX idx_violation_job ON violation (job_id, start_sec);
