import { CLASSIFICATION_LABELS, ROLE_LABELS } from './constants.js'

function toDate(value) {
  if (value instanceof Date) return Number.isNaN(value.getTime()) ? null : value
  if (value === null || value === undefined || value === '') return null
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? null : date
}

export function formatDate(value, options) {
  const date = toDate(value)
  if (!date) return '—'
  return new Intl.DateTimeFormat(undefined, options ?? { year: 'numeric', month: 'short', day: 'numeric' }).format(
    date,
  )
}

export function formatDateTime(value) {
  const date = toDate(value)
  if (!date) return '—'
  return new Intl.DateTimeFormat(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZoneName: 'short',
  }).format(date)
}

export function formatCount(value) {
  if (value === null || value === undefined || value === '') return '0'
  const number = Number(value)
  if (!Number.isFinite(number)) return String(value)
  return new Intl.NumberFormat().format(number)
}

export function formatFileSize(bytes) {
  if (!Number.isFinite(bytes) || bytes < 0) return '—'
  if (bytes < 1024) return `${bytes} B`
  const units = ['KB', 'MB', 'GB', 'TB']
  let value = bytes / 1024
  let unitIndex = 0
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024
    unitIndex += 1
  }
  const formatted = new Intl.NumberFormat(undefined, { maximumFractionDigits: value >= 10 ? 0 : 1 }).format(value)
  return `${formatted} ${units[unitIndex]}`
}

export function shortenHash(hash, start = 4, end = 4) {
  if (typeof hash !== 'string' || hash.trim() === '') return '—'
  const value = hash.trim()
  if (value.length <= start + end + 1) return value
  return `${value.slice(0, start)}…${value.slice(-end)}`
}

export function getInitials(name) {
  if (typeof name !== 'string') return '?'
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase()
}

export function formatRole(role) {
  return ROLE_LABELS[role] ?? role ?? '—'
}

export function formatClassification(classification) {
  return CLASSIFICATION_LABELS[classification] ?? classification ?? '—'
}
