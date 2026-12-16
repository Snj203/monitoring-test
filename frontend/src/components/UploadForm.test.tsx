import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { UploadForm } from './UploadForm'

describe('UploadForm (FR-01)', () => {
  it('rejects a file of the wrong type without sending it', async () => {
    const onUploaded = vi.fn()
    render(<UploadForm onUploaded={onUploaded} />)
    const input = screen.getByLabelText('Выбрать файл', { selector: 'input' })

    await userEvent.upload(input, new File(['x'], 'report.pdf', { type: 'application/pdf' }), { applyAccept: false })

    expect(screen.getByRole('alert')).toHaveTextContent('Загрузите MP4, MOV или AVI')
    expect(onUploaded).not.toHaveBeenCalled()
  })
})
