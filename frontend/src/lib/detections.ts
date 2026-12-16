import type { DetectionFrame } from '../api/types'

/**
 * Finds the analysed frame to draw at the given playback time: the last frame not later than `t`,
 * if it is not older than one sampling interval (otherwise boxes would stick after the object left).
 *
 * @param frames frames sorted by time
 * @param t current playback time in seconds
 * @param sampleFps how many frames per second were analysed
 * @returns the frame to draw, or `null`
 */
export function frameAt(frames: DetectionFrame[], t: number, sampleFps: number): DetectionFrame | null {
  let lo = 0
  let hi = frames.length - 1
  let found = -1
  while (lo <= hi) {
    const mid = (lo + hi) >> 1
    if (frames[mid].t <= t + 1e-6) {
      found = mid
      lo = mid + 1
    } else {
      hi = mid - 1
    }
  }
  if (found < 0) return null
  const maxAge = sampleFps > 0 ? 1 / sampleFps + 1e-6 : 1
  return t - frames[found].t <= maxAge ? frames[found] : null
}

/**
 * Checks the client-side upload rules before sending the file.
 *
 * @param file selected file
 * @param maxBytes size limit
 * @returns `'type'` or `'size'` for a rejected file, `null` if it can be sent
 */
export function checkUpload(file: File, maxBytes: number): 'type' | 'size' | null {
  const ext = file.name.split('.').pop()?.toLowerCase() ?? ''
  if (!['mp4', 'mov', 'avi'].includes(ext)) return 'type'
  if (file.size > maxBytes) return 'size'
  return null
}
