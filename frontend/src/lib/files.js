export const MAX_UPLOAD_BYTES = 50 * 1024 * 1024

export const ALLOWED_UPLOAD_EXTENSIONS = ['pdf', 'jpg', 'jpeg', 'png', 'txt', 'doc', 'docx']

export const ALLOWED_UPLOAD_MIME_TYPES = new Set([
  'application/pdf',
  'image/jpeg',
  'image/png',
  'text/plain',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/octet-stream',
])

export const FILE_ACCEPT =
  '.pdf,.jpg,.jpeg,.png,.txt,.doc,.docx,application/pdf,image/jpeg,image/png,text/plain,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document'

export function validateUploadFile(file) {
  if (!file) {
    return { code: 'FILE_REQUIRED', message: 'Choose a file to upload.' }
  }

  const name = typeof file.name === 'string' ? file.name : ''
  const extension = name.includes('.') ? name.split('.').pop().toLowerCase() : ''
  const mimeType = typeof file.type === 'string' ? file.type.toLowerCase() : ''
  const extensionAllowed = ALLOWED_UPLOAD_EXTENSIONS.includes(extension)
  const mimeAllowed = !mimeType || ALLOWED_UPLOAD_MIME_TYPES.has(mimeType)

  if (!extensionAllowed || !mimeAllowed) {
    return {
      code: 'FILE_TYPE_NOT_ALLOWED',
      message: 'File type not allowed. Upload a PDF, JPEG, PNG, TXT, DOC or DOCX file.',
    }
  }

  if (!Number.isFinite(file.size) || file.size <= 0) {
    return { code: 'FILE_EMPTY', message: 'The selected file is empty.' }
  }

  if (file.size > MAX_UPLOAD_BYTES) {
    return { code: 'FILE_TOO_LARGE', message: 'File is too large. Maximum size is 50 MB.' }
  }

  return null
}
