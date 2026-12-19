import { describe, expect, it } from 'vitest'
import {
  formatClassification,
  formatCount,
  formatDate,
  formatDateTime,
  formatFileSize,
  formatRole,
  getInitials,
  shortenHash,
} from './formatters.js'

describe('formatters', () => {
  it('shortens hashes and returns an em dash for empty values', () => {
    const hash = 'a3f9b2c1d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9c21e'
    expect(shortenHash(hash)).toBe('a3f9…c21e')
    expect(shortenHash('abc')).toBe('abc')
    expect(shortenHash('')).toBe('—')
    expect(shortenHash(null)).toBe('—')
  })

  it('formats counts with locale grouping', () => {
    expect(formatCount(0)).toBe('0')
    expect(formatCount(1234)).toBe(new Intl.NumberFormat().format(1234))
    expect(formatCount(null)).toBe('0')
  })

  it('formats file sizes', () => {
    expect(formatFileSize(0)).toBe('0 B')
    expect(formatFileSize(1024)).toMatch(/^1\sKB$/)
    expect(formatFileSize(1536)).toMatch(/^1[.,]5\sKB$/)
    expect(formatFileSize(50 * 1024 * 1024)).toMatch(/^50\sMB$/)
    expect(formatFileSize(-1)).toBe('—')
  })

  it('derives initials from names', () => {
    expect(getInitials('Asha Rao')).toBe('AR')
    expect(getInitials('  Meera  ')).toBe('ME')
    expect(getInitials('')).toBe('?')
    expect(getInitials(null)).toBe('?')
  })

  it('formats dates and returns an em dash for invalid dates', () => {
    expect(formatDate('2026-12-15T10:30:00Z', { year: 'numeric', timeZone: 'UTC' })).toContain('2026')
    expect(formatDate('not-a-date')).toBe('—')
    expect(formatDateTime(null)).toBe('—')
    expect(formatDateTime('2026-12-15T10:30:00Z')).not.toBe('—')
  })

  it('formats roles and classifications', () => {
    expect(formatRole('COURT_CLERK')).toBe('Court clerk')
    expect(formatRole('UNKNOWN')).toBe('UNKNOWN')
    expect(formatClassification('SECRET')).toBe('Secret')
    expect(formatClassification(undefined)).toBe('—')
  })
})
