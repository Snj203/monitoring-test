import type { Violation } from '../api/types'
import { itemLabel, ru } from '../i18n/ru'
import { formatTime } from '../lib/format'

interface Props {
  violations: Violation[]
  /** Called when the user picks a violation; the page jumps the video to its start. */
  onSelect: (violation: Violation) => void
  /** Id of the violation being shown, highlighted in the list. */
  activeId?: number | null
}

/**
 * List of violations with snapshots; clicking one jumps the video to that moment (FR-03).
 */
export function ViolationList({ violations, onSelect, activeId }: Props) {
  if (violations.length === 0) return <p className="muted">{ru.violationsEmpty}</p>
  return (
    <ul className="violations">
      {violations.map((v) => (
        <li key={v.id}>
          <button
            type="button"
            className={`violation${v.id === activeId ? ' violation-active' : ''}`}
            onClick={() => onSelect(v)}
            aria-label={`${ru.jumpTo} ${formatTime(v.startSec)}: ${itemLabel(v.itemType)}`}
          >
            {v.snapshotUrl ? <img src={v.snapshotUrl} alt="" loading="lazy" /> : <div className="no-snapshot" />}
            <span className="violation-text">
              <strong>{itemLabel(v.itemType)}</strong>
              <span>
                {formatTime(v.startSec)}–{formatTime(v.endSec)} · {Math.round(v.confidence * 100)}%
              </span>
            </span>
          </button>
        </li>
      ))}
    </ul>
  )
}
