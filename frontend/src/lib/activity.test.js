import { describe, expect, it } from 'vitest'
import { describeActivity, formatIntegrityStatus } from './activity.js'

describe('describeActivity', () => {
  it('formats document version uploads with the version number', () => {
    expect(
      describeActivity({
        userFullName: 'Rohan Mehta',
        action: 'DOCUMENT_VERSION_UPLOADED',
        documentTitle: 'FR-118',
        details: { versionNo: 2 },
      }),
    ).toBe('Rohan Mehta uploaded a new version of FR-118 v2')
  })

  it('formats case actions using the case number from details', () => {
    expect(
      describeActivity({
        userFullName: 'Asha Rao',
        action: 'CASE_UPDATED',
        details: { caseNumber: 'CR-2026-0157' },
      }),
    ).toBe('Asha Rao updated case CR-2026-0157')
  })

  it('falls back to email and humanizes unknown actions', () => {
    expect(
      describeActivity({
        userEmail: 'officer@infoveri.test',
        action: 'CUSTOM_ACTION',
      }),
    ).toBe('officer@infoveri.test custom action')
    expect(describeActivity(null)).toBe('')
  })
})

describe('formatIntegrityStatus', () => {
  it('turns backend integrity values into readable labels', () => {
    expect(formatIntegrityStatus('VERIFIED')).toBe('100% passed')
    expect(formatIntegrityStatus('PARTIAL')).toBe('Partial')
    expect(formatIntegrityStatus('FAILED')).toBe('Failed')
    expect(formatIntegrityStatus('UNVERIFIED')).toBe('Not checked')
    expect(formatIntegrityStatus(null)).toBe('—')
  })
})
