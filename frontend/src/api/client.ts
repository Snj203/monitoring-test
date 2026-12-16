import type { DetectionsDocument, Problem, VideoJob, VideoJobDetails } from './types'

/** Error with a message that can be shown to the user. */
export class ApiError extends Error {
  readonly status: number

  /**
   * @param status HTTP status, 0 for network errors
   * @param message text for the user
   */
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

/**
 * Reads the problem detail of a failed response.
 *
 * @param res failed response
 * @returns error with the server message, or a generic one
 */
async function toError(res: Response): Promise<ApiError> {
  try {
    const body = (await res.json()) as Problem
    return new ApiError(res.status, body.detail ?? body.title ?? `HTTP ${res.status}`)
  } catch {
    return new ApiError(res.status, `HTTP ${res.status}`)
  }
}

/**
 * GET a JSON resource.
 *
 * @param url API path
 * @returns parsed body
 * @throws ApiError on a non-2xx response
 */
async function getJson<T>(url: string): Promise<T> {
  const res = await fetch(url)
  if (!res.ok) throw await toError(res)
  return (await res.json()) as T
}

/**
 * Lists the latest uploaded videos.
 *
 * @returns jobs, newest first
 */
export function listVideos(): Promise<VideoJob[]> {
  return getJson<VideoJob[]>('/api/videos')
}

/**
 * Loads one video with its violations and playback link.
 *
 * @param id job id
 * @returns job details
 */
export function getVideo(id: string): Promise<VideoJobDetails> {
  return getJson<VideoJobDetails>(`/api/videos/${encodeURIComponent(id)}`)
}

/**
 * Loads per-frame boxes for the player.
 *
 * @param url `detectionsUrl` from the job details
 * @returns detections document
 */
export function getDetections(url: string): Promise<DetectionsDocument> {
  return getJson<DetectionsDocument>(url)
}

/**
 * Uploads a video with progress reporting (fetch has no upload progress, so XHR is used).
 *
 * @param file video file
 * @param onProgress called with 0..1 while the file is sent
 * @returns the created job
 * @throws ApiError with the server message if the upload is rejected
 */
export function uploadVideo(file: File, onProgress?: (fraction: number) => void): Promise<VideoJob> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', '/api/videos')
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onProgress?.(e.loaded / e.total)
    }
    xhr.onload = () => {
      let body: unknown = null
      try {
        body = JSON.parse(xhr.responseText)
      } catch {
        body = null
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(body as VideoJob)
      } else {
        const problem = body as Problem | null
        reject(new ApiError(xhr.status, problem?.detail ?? `HTTP ${xhr.status}`))
      }
    }
    xhr.onerror = () => reject(new ApiError(0, 'network'))
    const form = new FormData()
    form.append('file', file)
    xhr.send(form)
  })
}
