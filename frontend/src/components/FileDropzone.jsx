import { useId, useRef, useState } from 'react'
import { FileText, Upload, X } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { FILE_ACCEPT, MAX_UPLOAD_BYTES, validateUploadFile } from '../lib/files.js'
import { formatFileSize } from '../lib/formatters.js'
import { Button } from './Button.jsx'

export function FileDropzone({ file, onFileChange, error: externalError, disabled = false, className = '' }) {
  const inputRef = useRef(null)
  const inputId = useId()
  const errorId = useId()
  const hintId = useId()
  const [dragActive, setDragActive] = useState(false)
  const [localError, setLocalError] = useState(null)
  const error = externalError ?? localError

  function handleCandidate(candidate) {
    if (!candidate) return
    const validation = validateUploadFile(candidate)
    if (validation) {
      setLocalError(validation.message)
      onFileChange?.(null)
      return
    }
    setLocalError(null)
    onFileChange?.(candidate)
  }

  function handleDrop(event) {
    event.preventDefault()
    setDragActive(false)
    if (disabled) return
    handleCandidate(event.dataTransfer?.files?.[0])
  }

  function handleDragOver(event) {
    event.preventDefault()
    if (!disabled) setDragActive(true)
  }

  function handleDragLeave(event) {
    if (!event.currentTarget.contains(event.relatedTarget)) setDragActive(false)
  }

  function handleRemove() {
    setLocalError(null)
    onFileChange?.(null)
  }

  return (
    <div className={cn('flex w-full flex-col gap-2', className)}>
      <div
        onDragOver={handleDragOver}
        onDragLeave={handleDragLeave}
        onDrop={handleDrop}
        className={cn(
          'flex flex-col items-center justify-center gap-3 rounded-card border-2 border-dashed px-5 py-8 text-center',
          dragActive ? 'border-cyan bg-surface-hover' : 'border-border-btn bg-surface-nav/40',
          disabled ? 'opacity-60' : '',
        )}
      >
        <Upload className={cn('size-7', dragActive ? 'text-cyan' : 'text-text-muted')} aria-hidden="true" />
        <div>
          <p className="text-body font-semibold text-text">Drag a PDF, image or Word file here</p>
          <p id={hintId} className="mt-1 text-small text-text-muted">
            PDF, JPEG, PNG, TXT, DOC or DOCX · up to {formatFileSize(MAX_UPLOAD_BYTES)}
          </p>
        </div>
        <input
          ref={inputRef}
          id={inputId}
          type="file"
          accept={FILE_ACCEPT}
          aria-label="Choose file"
          className="sr-only"
          disabled={disabled}
          onChange={(event) => {
            handleCandidate(event.target.files?.[0])
            event.target.value = ''
          }}
        />
        <Button type="button" variant="secondary" onClick={() => inputRef.current?.click()} disabled={disabled}>
          Choose file
        </Button>
      </div>

      {file ? (
        <div className="flex items-center justify-between gap-3 rounded-control border border-border bg-surface-nav px-3.5 py-3">
          <div className="flex min-w-0 items-center gap-2.5">
            <FileText className="size-5 shrink-0 text-cyan" aria-hidden="true" />
            <div className="min-w-0">
              <p className="truncate text-body font-semibold text-text">{file.name}</p>
              <p className="text-small text-text-muted">{formatFileSize(file.size)}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={handleRemove}
            aria-label={`Remove ${file.name}`}
            disabled={disabled}
            className="inline-flex size-11 shrink-0 items-center justify-center rounded-control text-text-muted hover:bg-surface-hover hover:text-text disabled:cursor-not-allowed disabled:opacity-50"
          >
            <X className="size-4" aria-hidden="true" />
          </button>
        </div>
      ) : null}

      {error ? (
        <p id={errorId} role="alert" className="text-small text-danger">
          {error}
        </p>
      ) : null}
    </div>
  )
}
