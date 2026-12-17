/** Processing status of an uploaded video (FR-01). */
export type VideoJobStatus = 'QUEUED' | 'PROCESSING' | 'DONE' | 'FAILED'

/** Short view of a video job, as returned by the list and upload endpoints. */
export interface VideoJob {
  id: string
  originalFilename: string
  sizeBytes: number
  status: VideoJobStatus
  errorMessage: string | null
  createdAt: string
  updatedAt: string
}

/** Normalized box `[x1, y1, x2, y2]`, each value 0..1 of the frame size. */
export type Box = [number, number, number, number]

/** A violation found in a video (FR-03). */
export interface Violation {
  id: number
  itemType: string
  startSec: number
  endSec: number
  confidence: number
  box: Box
  snapshotUrl: string | null
}

/** Full view of a video job for the result page. */
export interface VideoJobDetails extends VideoJob {
  durationSec: number | null
  fps: number | null
  width: number | null
  height: number | null
  videoUrl: string
  detectionsUrl: string | null
  violations: Violation[]
}

/** One box drawn by the player. */
export interface FrameBox {
  cls: string
  conf: number
  box: Box
  violation: string | null
  /** Track id of the person (FR-04); null while unconfirmed or with tracking off, absent in old results. */
  track?: number | null
}

/** Boxes of one analysed frame. */
export interface DetectionFrame {
  t: number
  boxes: FrameBox[]
}

/** Per-frame detections written by the CV service. */
export interface DetectionsDocument {
  version: number
  width: number
  height: number
  sampleFps: number
  frames: DetectionFrame[]
}

/** Error body of the API (RFC 9457 problem detail). */
export interface Problem {
  status: number
  title?: string
  detail?: string
}
