export function slugifyHeading(text) {
  return String(text ?? '')
    .toLowerCase()
    .replace(/[`*_~]/g, '')
    .replace(/&[a-z]+;/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
}

export function stripInlineMarkdown(text) {
  return String(text ?? '')
    .replace(/!\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
    .replace(/[`*_~]/g, '')
    .trim()
}

export function extractHeadings(markdown, level = 2) {
  const headings = []
  const seen = new Map()
  let inFence = false

  for (const line of String(markdown ?? '').split(/\r?\n/)) {
    if (/^\s*(```|~~~)/.test(line)) {
      inFence = !inFence
      continue
    }
    if (inFence) continue
    const match = line.match(new RegExp(`^${'#'.repeat(level)}\\s+(.+?)\\s*#*$`))
    if (!match) continue
    const text = stripInlineMarkdown(match[1])
    const base = slugifyHeading(text)
    const count = seen.get(base) ?? 0
    seen.set(base, count + 1)
    headings.push({ id: count === 0 ? base : `${base}-${count}`, text })
  }

  return headings
}

export function splitLeadingTitle(markdown) {
  const lines = String(markdown ?? '').split(/\r?\n/)
  const firstContentIndex = lines.findIndex((line) => line.trim() !== '')
  if (firstContentIndex === -1) return { title: '', body: '' }
  const firstLine = lines[firstContentIndex]
  if (!/^#\s+/.test(firstLine)) return { title: '', body: String(markdown ?? '') }
  const title = stripInlineMarkdown(firstLine.replace(/^#\s+/, ''))
  const body = [...lines.slice(0, firstContentIndex), ...lines.slice(firstContentIndex + 1)].join('\n')
  return { title, body }
}

export function parseLegalMeta(markdown) {
  const text = String(markdown ?? '')
  const versionMatch = text.match(/\*\*Version:\*\*\s*([^\r\n]+)/i)
  const dateMatch = text.match(/\*\*(?:Effective date|Last updated):\*\*\s*([^\r\n]+)/i)
  return {
    version: versionMatch ? versionMatch[1].trim() : null,
    lastUpdated: dateMatch ? dateMatch[1].replace(/\s{2,}$/, '').trim() : null,
  }
}
