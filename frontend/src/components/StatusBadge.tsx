import type { VideoJobStatus } from '../api/types'
import { ru } from '../i18n/ru'

/**
 * Colored label with the processing status.
 *
 * @param props.status job status
 */
export function StatusBadge({ status }: { status: VideoJobStatus }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{ru.status[status]}</span>
}
