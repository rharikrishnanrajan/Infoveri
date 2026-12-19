import { describe, expect, it } from 'vitest'
import { MAX_UPLOAD_BYTES, validateUploadFile } from './files.js'

describe('validateUploadFile', () => {
  it('accepts allowed file types within the size limit', () => {
    const pdf = new File(['%PDF-1.4'], 'report.pdf', { type: 'application/pdf' })
    expect(validateUploadFile(pdf)).toBeNull()

    const docx = new File(['x'], 'statement.docx', {
      type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    })
    expect(validateUploadFile(docx)).toBeNull()
  })

  it('rejects unsupported extensions and MIME types', () => {
    const exe = new File(['x'], 'payload.exe', { type: 'application/x-msdownload' })
    expect(validateUploadFile(exe)).toMatchObject({ code: 'FILE_TYPE_NOT_ALLOWED' })

    const disguised = new File(['x'], 'report.pdf', { type: 'application/x-msdownload' })
    expect(validateUploadFile(disguised)).toMatchObject({ code: 'FILE_TYPE_NOT_ALLOWED' })
  })

  it('rejects files larger than 50 MB', () => {
    const big = { name: 'large.pdf', type: 'application/pdf', size: MAX_UPLOAD_BYTES + 1 }
    expect(validateUploadFile(big)).toMatchObject({ code: 'FILE_TOO_LARGE' })
  })

  it('rejects empty files and missing files', () => {
    const empty = new File([], 'empty.pdf', { type: 'application/pdf' })
    expect(validateUploadFile(empty)).toMatchObject({ code: 'FILE_EMPTY' })
    expect(validateUploadFile(null)).toMatchObject({ code: 'FILE_REQUIRED' })
  })
})
