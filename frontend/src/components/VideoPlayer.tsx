import { useEffect, useRef, type RefObject } from 'react'
import type { DetectionsDocument } from '../api/types'
import { frameAt } from '../lib/detections'

interface Props {
  /** Playback URL of the original video. */
  src: string
  /** Boxes to draw; `null` while not loaded. */
  detections: DetectionsDocument | null
  /** Whether to draw the boxes. */
  showBoxes: boolean
  /** Ref to the video element, so the parent can seek. */
  videoRef: RefObject<HTMLVideoElement | null>
}

/**
 * Video with bounding boxes drawn on a canvas on top of it (FR-03).
 * Violations are red, other detections green.
 */
export function VideoPlayer({ src, detections, showBoxes, videoRef }: Props) {
  const canvasRef = useRef<HTMLCanvasElement>(null)

  useEffect(() => {
    const video = videoRef.current
    const canvas = canvasRef.current
    if (!video || !canvas) return
    let raf = 0

    /** Draws the boxes of the frame at the current playback time. */
    const draw = () => {
      const ctx = canvas.getContext('2d')
      if (!ctx) return
      const w = video.clientWidth
      const h = video.clientHeight
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w
        canvas.height = h
      }
      ctx.clearRect(0, 0, w, h)
      if (!showBoxes || !detections) return
      const frame = frameAt(detections.frames, video.currentTime, detections.sampleFps)
      if (!frame) return
      ctx.lineWidth = 2
      ctx.font = '12px system-ui, sans-serif'
      for (const b of frame.boxes) {
        const [x1, y1, x2, y2] = b.box
        const color = b.violation ? '#e5484d' : '#30a46c'
        ctx.strokeStyle = color
        ctx.strokeRect(x1 * w, y1 * h, (x2 - x1) * w, (y2 - y1) * h)
        const label = `${b.cls} ${Math.round(b.conf * 100)}%`
        const tw = ctx.measureText(label).width + 6
        ctx.fillStyle = color
        ctx.fillRect(x1 * w, Math.max(0, y1 * h - 16), tw, 16)
        ctx.fillStyle = '#fff'
        ctx.fillText(label, x1 * w + 3, Math.max(12, y1 * h - 4))
      }
    }

    /** Redraws on every animation frame while the video plays. */
    const loop = () => {
      draw()
      if (!video.paused && !video.ended) raf = requestAnimationFrame(loop)
    }
    /** Starts the drawing loop. */
    const onPlay = () => {
      cancelAnimationFrame(raf)
      raf = requestAnimationFrame(loop)
    }
    const events = ['seeked', 'loadeddata', 'pause'] as const
    video.addEventListener('play', onPlay)
    events.forEach((ev) => video.addEventListener(ev, draw))
    window.addEventListener('resize', draw)
    draw()
    return () => {
      cancelAnimationFrame(raf)
      video.removeEventListener('play', onPlay)
      events.forEach((ev) => video.removeEventListener(ev, draw))
      window.removeEventListener('resize', draw)
    }
  }, [detections, showBoxes, videoRef])

  return (
    <div className="player">
      <video ref={videoRef} src={src} controls preload="metadata" />
      <canvas ref={canvasRef} aria-hidden="true" />
    </div>
  )
}
