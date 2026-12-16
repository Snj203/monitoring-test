import { useRef, useState, type DragEvent } from 'react'
import { ApiError, uploadVideo } from '../api/client'
import type { VideoJob } from '../api/types'
import { checkUpload } from '../lib/detections'
import { ru } from '../i18n/ru'

/** Upload limit, same as on the server (FR-01). */
export const MAX_UPLOAD_BYTES = 500 * 1024 * 1024

/**
 * Drop zone and file picker for video upload with progress and error messages (FR-01).
 *
 * @param props.onUploaded called with the created job
 */
export function UploadForm({ onUploaded }: { onUploaded: (job: VideoJob) => void }) {
  const input = useRef<HTMLInputElement>(null)
  const [progress, setProgress] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [dragOver, setDragOver] = useState(false)

  /**
   * Validates and sends one file.
   *
   * @param file selected or dropped file
   */
  async function send(file: File) {
    setError(null)
    const problem = checkUpload(file, MAX_UPLOAD_BYTES)
    if (problem) {
      setError(problem === 'type' ? ru.uploadWrongType : ru.uploadTooLarge)
      return
    }
    setProgress(0)
    try {
      onUploaded(await uploadVideo(file, setProgress))
    } catch (e) {
      const status = e instanceof ApiError ? e.status : 0
      setError(status === 0 ? ru.networkError : (e as Error).message)
    } finally {
      setProgress(null)
      if (input.current) input.current.value = ''
    }
  }

  /**
   * Sends the first dropped file.
   *
   * @param e drop event
   */
  function onDrop(e: DragEvent) {
    e.preventDefault()
    setDragOver(false)
    const file = e.dataTransfer.files[0]
    if (file) void send(file)
  }

  return (
    <section className="card">
      <h2>{ru.uploadTitle}</h2>
      <div
        className={`dropzone${dragOver ? ' dropzone-active' : ''}`}
        onDragOver={(e) => {
          e.preventDefault()
          setDragOver(true)
        }}
        onDragLeave={() => setDragOver(false)}
        onDrop={onDrop}
      >
        <p>{ru.uploadHint}</p>
        <button type="button" onClick={() => input.current?.click()} disabled={progress !== null}>
          {ru.uploadChoose}
        </button>
        <input
          ref={input}
          type="file"
          accept=".mp4,.mov,.avi,video/mp4,video/quicktime,video/x-msvideo"
          hidden
          aria-label={ru.uploadChoose}
          onChange={(e) => {
            const file = e.target.files?.[0]
            if (file) void send(file)
          }}
        />
      </div>
      {progress !== null && (
        <div className="progress" role="progressbar" aria-valuenow={Math.round(progress * 100)} aria-label={ru.uploading}>
          <div className="progress-bar" style={{ width: `${progress * 100}%` }} />
        </div>
      )}
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
    </section>
  )
}
