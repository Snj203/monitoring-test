import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError, getDetections, getVideo } from '../api/client'
import type { DetectionsDocument, VideoJobDetails, Violation } from '../api/types'
import { StatusBadge } from '../components/StatusBadge'
import { VideoPlayer } from '../components/VideoPlayer'
import { ViolationList } from '../components/ViolationList'
import { ru } from '../i18n/ru'
import { usePolling } from '../lib/usePolling'

/**
 * Result of one video: player with boxes and the list of violations (FR-03).
 * While the video is queued or processing, the page polls the status.
 */
export function VideoResultPage() {
  const { id = '' } = useParams()
  const videoRef = useRef<HTMLVideoElement | null>(null)
  const [job, setJob] = useState<VideoJobDetails | null>(null)
  const [detections, setDetections] = useState<DetectionsDocument | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [showBoxes, setShowBoxes] = useState(true)
  const [activeId, setActiveId] = useState<number | null>(null)

  /** Reloads the job details. */
  const load = useCallback(() => {
    getVideo(id)
      .then((data) => {
        setJob(data)
        setError(null)
      })
      .catch((e) => setError(e instanceof ApiError && e.status === 404 ? ru.notFound : ru.networkError))
  }, [id])

  useEffect(load, [load])
  usePolling(load, job?.status === 'QUEUED' || job?.status === 'PROCESSING')

  const detectionsUrl = job?.detectionsUrl
  useEffect(() => {
    if (!detectionsUrl) return
    getDetections(detectionsUrl)
      .then(setDetections)
      .catch(() => setDetections(null))
  }, [detectionsUrl])

  /**
   * Jumps the player to the start of a violation.
   *
   * @param v selected violation
   */
  function select(v: Violation) {
    setActiveId(v.id)
    const video = videoRef.current
    if (!video) return
    video.currentTime = v.startSec
    video.pause()
  }

  if (error) {
    return (
      <section className="card">
        <Link to="/">{ru.back}</Link>
        <p className="error" role="alert">
          {error}
        </p>
      </section>
    )
  }
  if (!job) return <p className="muted">{ru.loading}</p>

  return (
    <>
      <div className="page-head">
        <Link to="/">{ru.back}</Link>
        <h2>{job.originalFilename}</h2>
        <StatusBadge status={job.status} />
      </div>
      {job.status === 'QUEUED' && <p className="muted">{ru.queuedHint}</p>}
      {job.status === 'PROCESSING' && <p className="muted">{ru.processingHint}</p>}
      {job.status === 'FAILED' && (
        <p className="error" role="alert">
          {ru.failedHint}: {job.errorMessage}
        </p>
      )}
      <div className="result">
        <section className="card">
          <VideoPlayer src={job.videoUrl} detections={detections} showBoxes={showBoxes} videoRef={videoRef} />
          <label className="toggle">
            <input type="checkbox" checked={showBoxes} onChange={(e) => setShowBoxes(e.target.checked)} />
            {ru.showBoxes}
          </label>
        </section>
        {job.status === 'DONE' && (
          <section className="card">
            <h3>
              {ru.violationsTitle} ({job.violations.length})
            </h3>
            <ViolationList violations={job.violations} onSelect={select} activeId={activeId} />
          </section>
        )}
      </div>
    </>
  )
}
