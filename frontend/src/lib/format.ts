/**
 * Formats seconds as `m:ss` (or `h:mm:ss` for long videos).
 *
 * @param seconds time in seconds
 * @returns formatted time
 */
export function formatTime(seconds: number): string {
  const total = Math.max(0, Math.floor(seconds))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = String(total % 60).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${s}` : `${m}:${s}`
}

/**
 * Formats a file size in megabytes.
 *
 * @param bytes size in bytes
 * @returns size like `12.3 MB`
 */
export function formatSize(bytes: number): string {
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

/**
 * Formats an ISO timestamp in the user's locale.
 *
 * @param iso ISO-8601 timestamp
 * @returns local date and time
 */
export function formatDate(iso: string): string {
  return new Date(iso).toLocaleString('ru-RU', { dateStyle: 'short', timeStyle: 'short' })
}
