import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { listVideos } from '../api/client'
import type { VideoJob } from '../api/types'
import { StatusBadge } from '../components/StatusBadge'
import { UploadForm } from '../components/UploadForm'
import { ru } from '../i18n/ru'
import { formatDate, formatSize } from '../lib/format'
import { usePolling } from '../lib/usePolling'

/**
 * Upload form and the list of uploaded videos with live statuses (FR-01).
 */
export function VideosPage() {
  const navigate = useNavigate()
  const [jobs, setJobs] = useState<VideoJob[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  /** Reloads the job list. */
  const load = useCallback(() => {
    listVideos()
      .then((data) => {
        setJobs(data)
        setError(null)
      })
      .catch(() => setError(ru.networkError))
  }, [])

  useEffect(load, [load])
  usePolling(load, jobs?.some((j) => j.status === 'QUEUED' || j.status === 'PROCESSING') ?? false)

  return (
    <>
      <UploadForm onUploaded={(job) => navigate(`/videos/${job.id}`)} />
      <section className="card">
        <h2>{ru.videosTitle}</h2>
        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}
        {jobs === null && !error && <p className="muted">{ru.loading}</p>}
        {jobs?.length === 0 && <p className="muted">{ru.videosEmpty}</p>}
        {jobs && jobs.length > 0 && (
          <table>
            <thead>
              <tr>
                <th>{ru.colFile}</th>
                <th>{ru.colSize}</th>
                <th>{ru.colStatus}</th>
                <th>{ru.colUploaded}</th>
              </tr>
            </thead>
            <tbody>
              {jobs.map((j) => (
                <tr key={j.id}>
                  <td>
                    <Link to={`/videos/${j.id}`}>{j.originalFilename}</Link>
                  </td>
                  <td>{formatSize(j.sizeBytes)}</td>
                  <td>
                    <StatusBadge status={j.status} />
                  </td>
                  <td>{formatDate(j.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  )
}
