import { describe, expect, it } from 'vitest'
import {
  extractHeadings,
  parseLegalMeta,
  slugifyHeading,
  splitLeadingTitle,
  stripInlineMarkdown,
} from './markdown.js'

const SAMPLE = `# Infoveri – Terms and Conditions

**Version:** 1.0  
**Effective date:** 01 January 2027

Intro text.

## 1. About these Terms

Body text.

## 9A. Minors & children

More text.

\`\`\`
## Not a heading
\`\`\`

## 1. About these Terms
`

describe('legal markdown helpers', () => {
  it('splits the leading H1 into a title and body', () => {
    const { title, body } = splitLeadingTitle(SAMPLE)
    expect(title).toBe('Infoveri – Terms and Conditions')
    expect(body).not.toMatch(/^# Infoveri/m)
    expect(body).toContain('**Version:** 1.0')
  })

  it('returns an empty title when the document does not start with an H1', () => {
    const { title, body } = splitLeadingTitle('**Version:** 1.0\n\nText')
    expect(title).toBe('')
    expect(body).toBe('**Version:** 1.0\n\nText')
  })

  it('reads version and effective date metadata', () => {
    expect(parseLegalMeta(SAMPLE)).toEqual({ version: '1.0', lastUpdated: '01 January 2027' })
  })

  it('accepts a Last updated label as well as Effective date', () => {
    expect(parseLegalMeta('**Version:** 2.1\n**Last updated:** 5 March 2027')).toEqual({
      version: '2.1',
      lastUpdated: '5 March 2027',
    })
  })

  it('extracts H2 headings, skips fenced code, and de-duplicates ids', () => {
    const headings = extractHeadings(SAMPLE, 2)
    expect(headings).toEqual([
      { id: '1-about-these-terms', text: '1. About these Terms' },
      { id: '9a-minors-children', text: '9A. Minors & children' },
      { id: '1-about-these-terms-1', text: '1. About these Terms' },
    ])
  })

  it('slugifies and strips inline markdown consistently', () => {
    expect(slugifyHeading('1. About `these` Terms')).toBe('1-about-these-terms')
    expect(stripInlineMarkdown('**Bold** and [link](https://example.org)')).toBe('Bold and link')
  })
})
