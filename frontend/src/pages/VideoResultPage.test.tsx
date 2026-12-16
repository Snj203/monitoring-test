import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { VideoJobDetails } from '../api/types'
import { VideoResultPage } from './VideoResultPage'

const job: VideoJobDetails = {
  id: 'j1',
  originalFilename: 'site.mp4',
  sizeBytes: 1000,
  status: 'DONE',
  errorMessage: null,
  createdAt: '2026-12-16T10:00:00Z',
  updatedAt: '2026-12-16T10:01:00Z',
  durationSec: 60,
  fps: 25,
  width: 1280,
  height: 720,
  videoUrl: 'http://storage/video.mp4',
  detectionsUrl: '/api/videos/j1/detections',
  violations: [
    { id: 1, itemType: 'NO_HARDHAT', startSec: 12.4, endSec: 15, confidence: 0.81, box: [0, 0, 1, 1], snapshotUrl: null },
    { id: 2, itemType: 'NO_VEST', startSec: 41, endSec: 44, confidence: 0.7, box: [0, 0, 1, 1], snapshotUrl: null },
  ],
}

function mockApi(body: unknown, status = 200) {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string) => {
      if (url.endsWith('/detections')) {
        return new Response(JSON.stringify({ version: 1, width: 1280, height: 720, sampleFps: 5, frames: [] }))
      }
      return new Response(JSON.stringify(body), { status })
    }),
  )
}

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/videos/j1']}>
      <Routes>
        <Route path="/videos/:id" element={<VideoResultPage />} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('VideoResultPage (FR-03)', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('clicking a violation jumps the video to its second', async () => {
    mockApi(job)
    const { container } = renderPage()
    const button = await screen.findByRole('button', { name: /0:41: Нет жилета/ })
    const video = container.querySelector('video') as HTMLVideoElement
    video.pause = vi.fn()

    await userEvent.click(button)

    expect(video.currentTime).toBe(41)
    expect(button).toHaveClass('violation-active')
  })

  it('lists violations with type and time range', async () => {
    mockApi(job)
    renderPage()
    expect(await screen.findByText('Нет каски')).toBeInTheDocument()
    expect(screen.getByText(/0:12–0:15/)).toBeInTheDocument()
    expect(screen.getByText(/Нарушения \(2\)/)).toBeInTheDocument()
  })

  it('shows the failure reason', async () => {
    mockApi({ ...job, status: 'FAILED', errorMessage: 'Video cannot be opened.', violations: [] })
    renderPage()
    expect(await screen.findByRole('alert')).toHaveTextContent('Video cannot be opened.')
  })

  it('shows not found for an unknown id', async () => {
    mockApi({ status: 404, detail: 'not found' }, 404)
    renderPage()
    expect(await screen.findByRole('alert')).toHaveTextContent('Видео не найдено.')
  })
})
