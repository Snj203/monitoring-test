import { useEffect, useRef } from 'react'

/**
 * Calls `callback` every `intervalMs` while `active` is true.
 *
 * @param callback function to call; the latest version is always used
 * @param active whether polling runs
 * @param intervalMs delay between calls
 */
export function usePolling(callback: () => void, active: boolean, intervalMs = 3000): void {
  const saved = useRef(callback)
  useEffect(() => {
    saved.current = callback
  }, [callback])
  useEffect(() => {
    if (!active) return
    const id = window.setInterval(() => saved.current(), intervalMs)
    return () => window.clearInterval(id)
  }, [active, intervalMs])
}
