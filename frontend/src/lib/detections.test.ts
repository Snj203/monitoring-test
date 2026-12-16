import { describe, expect, it } from 'vitest'
import { checkUpload, frameAt } from './detections'
import { formatTime } from './format'

const frames = [0, 0.2, 0.4, 1.4].map((t) => ({ t, boxes: [] }))

describe('frameAt', () => {
  it('returns the last frame not later than the time', () => {
    expect(frameAt(frames, 0.3, 5)?.t).toBe(0.2)
    expect(frameAt(frames, 0.4, 5)?.t).toBe(0.4)
  })

  it('returns null before the first frame and in gaps longer than one sample', () => {
    expect(frameAt([{ t: 1, boxes: [] }], 0.5, 5)).toBeNull()
    expect(frameAt(frames, 1.0, 5)).toBeNull()
  })
})

describe('checkUpload', () => {
  const file = (name: string, size: number) => new File([new Uint8Array(size)], name)

  it('accepts mp4, mov and avi', () => {
    expect(checkUpload(file('a.MP4', 10), 100)).toBeNull()
    expect(checkUpload(file('a.mov', 10), 100)).toBeNull()
    expect(checkUpload(file('a.avi', 10), 100)).toBeNull()
  })

  it('rejects other types and large files', () => {
    expect(checkUpload(file('a.pdf', 10), 100)).toBe('type')
    expect(checkUpload(file('a.mp4', 200), 100)).toBe('size')
  })
})

describe('formatTime', () => {
  it('formats minutes and hours', () => {
    expect(formatTime(12.4)).toBe('0:12')
    expect(formatTime(75)).toBe('1:15')
    expect(formatTime(3725)).toBe('1:02:05')
  })
})
