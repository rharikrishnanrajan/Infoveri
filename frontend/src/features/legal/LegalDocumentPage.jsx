import { useMemo } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import ReactMarkdown from 'react-markdown'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'
import { ArrowLeft, Printer } from 'lucide-react'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Logo } from '../../components/Logo.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'
import { useAuth } from '../../hooks/useAuth.js'
import { extractHeadings, parseLegalMeta, slugifyHeading, splitLeadingTitle } from '../../lib/markdown.js'

const DOCUMENTS = {
  terms: { file: 'TERMS_AND_CONDITIONS.md', fallbackTitle: 'Terms and Conditions' },
  privacy: { file: 'PRIVACY_POLICY.md', fallbackTitle: 'Privacy Policy' },
}

async function loadLegalDocument(file) {
  const base = import.meta.env.BASE_URL || '/'
  const response = await fetch(`${base}legal/${file}`, { headers: { Accept: 'text/markdown, text/plain' } })
  if (!response.ok) throw new Error('Unable to load this document. Try again.')
  return response.text()
}

function reactNodeText(node) {
  if (typeof node === 'string' || typeof node === 'number') return String(node)
  if (Array.isArray(node)) return node.map(reactNodeText).join('')
  if (node && typeof node === 'object' && node.props) return reactNodeText(node.props.children)
  return ''
}

function TableOfContents({ headings, onNavigate }) {
  return (
    <nav aria-label="Table of contents" className="flex flex-col gap-1">
      {headings.map((heading) => (
        <a
          key={heading.id}
          href={`#${heading.id}`}
          onClick={onNavigate}
          className="rounded-nav px-2 py-1.5 text-small text-text-muted hover:bg-surface-hover hover:text-text"
        >
          {heading.text}
        </a>
      ))}
    </nav>
  )
}

export default function LegalDocumentPage({ doc = 'terms' }) {
  const config = DOCUMENTS[doc] ?? DOCUMENTS.terms
  const { isAuthenticated } = useAuth()

  const { data: markdown = '', isLoading, isError, error, refetch } = useQuery({
    queryKey: ['legal-document', doc],
    queryFn: () => loadLegalDocument(config.file),
    staleTime: Infinity,
    retry: 1,
  })

  const parsed = useMemo(() => {
    const titleData = splitLeadingTitle(markdown)
    return {
      title: titleData.title || config.fallbackTitle,
      body: titleData.body,
      meta: parseLegalMeta(markdown),
      headings: extractHeadings(titleData.body, 2),
    }
  }, [markdown, config.fallbackTitle])

  const components = useMemo(
    () => ({
      h2: ({ children }) => {
        const id = slugifyHeading(reactNodeText(children))
        return <h2 id={id || undefined}>{children}</h2>
      },
      a: ({ href = '', children, title }) => {
        if (href.startsWith('/') && !href.startsWith('//')) {
          return (
            <Link to={href} title={title}>
              {children}
            </Link>
          )
        }
        const external = /^https?:\/\//i.test(href)
        return (
          <a href={href} title={title} {...(external ? { target: '_blank', rel: 'noreferrer' } : {})}>
            {children}
          </a>
        )
      },
    }),
    [],
  )

  const homePath = isAuthenticated ? '/' : '/login'

  return (
    <div className="flex min-h-screen flex-col">
      <header className="sticky top-0 z-30 border-b border-border bg-bg/95 backdrop-blur-sm print:hidden">
        <div className="mx-auto flex h-16 w-full max-w-6xl items-center justify-between gap-3 px-4 md:px-10">
          <Link to={homePath} aria-label="Infoveri home" className="inline-flex min-h-11 items-center">
            <Logo size="sm" />
          </Link>
          <div className="flex items-center gap-2">
            <Link
              to={homePath}
              className="inline-flex min-h-11 items-center gap-2 rounded-control px-3 text-small font-semibold text-text-muted hover:bg-surface-hover hover:text-text"
            >
              <ArrowLeft className="size-4" aria-hidden="true" />
              <span className="hidden sm:inline">{isAuthenticated ? 'Back to app' : 'Sign in'}</span>
            </Link>
            <Button
              size="sm"
              variant="secondary"
              onClick={() => window.print()}
              aria-label="Print this page"
            >
              <Printer className="size-4" aria-hidden="true" />
              <span className="hidden sm:inline">Print</span>
            </Button>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 md:px-10 md:py-10">
        {isLoading ? (
          <div className="flex flex-col gap-4">
            <Skeleton className="h-8 w-2/3 max-w-md" />
            <Skeleton className="h-4 w-48" />
            <Card>
              <div className="flex flex-col gap-3">
                {Array.from({ length: 10 }, (_, index) => (
                  <Skeleton key={index} className="h-4 w-full" />
                ))}
              </div>
            </Card>
          </div>
        ) : null}

        {isError ? (
          <div className="mx-auto flex max-w-lg flex-col gap-3">
            <Alert tone="error">{error?.message || 'Unable to load this document.'}</Alert>
            <Button variant="secondary" onClick={() => refetch()} className="self-start">
              Try again
            </Button>
          </div>
        ) : null}

        {!isLoading && !isError ? (
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-[220px_minmax(0,1fr)]">
            <aside className="hidden lg:block print:hidden">
              <div className="sticky top-24">
                <p className="mb-2 text-table-head font-semibold tracking-[0.04em] text-text-muted uppercase">
                  Contents
                </p>
                <TableOfContents headings={parsed.headings} />
              </div>
            </aside>

            <div className="min-w-0">
              <header className="mb-4">
                <h1 className="text-page-title-mobile font-bold text-text md:text-page-title">
                  {parsed.title}
                </h1>
                <p className="mt-2 text-small text-text-muted">
                  {parsed.meta.version ? `Version ${parsed.meta.version} · ` : ''}
                  Last updated: {parsed.meta.lastUpdated || 'not specified'}
                </p>
              </header>

              {parsed.headings.length > 0 ? (
                <details className="mb-4 rounded-card border border-border bg-surface-nav p-4 lg:hidden print:hidden">
                  <summary className="min-h-11 cursor-pointer text-body font-semibold text-text">
                    Contents
                  </summary>
                  <div className="mt-2">
                    <TableOfContents headings={parsed.headings} />
                  </div>
                </details>
              ) : null}

              <article className="legal-article legal-prose rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 shadow-card md:p-8">
                <ReactMarkdown
                  remarkPlugins={[remarkGfm]}
                  rehypePlugins={[rehypeSanitize]}
                  components={components}
                >
                  {parsed.body}
                </ReactMarkdown>
              </article>
            </div>
          </div>
        ) : null}
      </main>
    </div>
  )
}
