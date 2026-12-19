import { useState, useCallback } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { useDebounce } from '../../hooks/useDebounce.js'
import { Search, Filter, Image, FileText, FileType } from 'lucide-react'
import { search } from '../../api/search.js'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Card } from '../../components/Card.jsx'
import { Button } from '../../components/Button.jsx'
import { Input } from '../../components/Input.jsx'
import { Select } from '../../components/Select.jsx'
import { Tag } from '../../components/Tag.jsx'
import { HashText } from '../../components/HashText.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'

const TYPE_ICONS = {
  PDF: <FileText className="size-4" aria-hidden="true" />,
  IMAGE: <Image className="size-4" aria-hidden="true" />,
  TEXT: <FileText className="size-4" aria-hidden="true" />,
  WORD: <FileType className="size-4" aria-hidden="true" />,
}

export default function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [query, setQuery] = useState(searchParams.get('q') ?? '')
  const [debouncedQuery] = useDebounce(query, 300)
  const [caseFilter, setCaseFilter] = useState(searchParams.get('caseId') ?? '')
  const [typeFilter, setTypeFilter] = useState(searchParams.get('type') ?? '')
  const [classificationFilter, setClassificationFilter] = useState(searchParams.get('classification') ?? '')

  const { data: results, isLoading } = useQuery({
    queryKey: ['search', debouncedQuery, caseFilter, typeFilter, classificationFilter],
    queryFn: () =>
      search({
        q: debouncedQuery || undefined,
        caseId: caseFilter || undefined,
        type: typeFilter || undefined,
        classification: classificationFilter || undefined,
      }).then((r) => r.content ?? []),
    enabled: !!debouncedQuery,
  })

  const handleSearch = useCallback((nextQuery) => {
    setQuery(nextQuery)
    setSearchParams({ q: nextQuery }, { replace: true })
  }, [setSearchParams])

  if (isLoading && !query) {
    return (
      <div className="flex min-h-screen flex-col">
        <PageHeader title="Search" subtitle="Find documents across your cases." />
        <div className="mx-auto w-full max-w-4xl px-4 py-6 md:px-10 md:py-8">
          <div className="flex flex-col items-center justify-center min-h-[400px]">
            <Skeleton className="h-4 w-1/2" />
            <Skeleton className="h-4 w-3/4 mt-4" />
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="flex min-h-screen flex-col">
      <PageHeader title="Search" subtitle="Full-text search across cases, titles, tags and content." />

      <div className="mx-auto w-full max-w-6xl px-4 py-6 md:px-10 md:py-8">
        <Card title="Search">
          <div className="grid gap-4 md:grid-cols-4 lg:gap-6">
            <Input
              label="Search"
              value={query}
              onChange={(e) => handleSearch(e.target.value)}
              placeholder="Search documents…"
              leftIcon={<Search className="size-5" aria-hidden="true" />}
              className="md:col-span-2"
            />
            <Select
              label="Case"
              value={caseFilter}
              onChange={(e) => setCaseFilter(e.target.value)}
            >
              <option value="">Any case</option>
              <option value="CASE-2026-014">CASE-2026-014 — Forensic lab report</option>
              <option value="CASE-2026-009">CASE-2026-009 — Witness statement</option>
            </Select>
            <Select
              label="Type"
              value={typeFilter}
              onChange={(e) => setTypeFilter(e.target.value)}
            >
              <option value="">Any type</option>
              <option value="PDF">PDF</option>
              <option value="IMAGE">Image</option>
              <option value="TEXT">Text</option>
              <option value="WORD">Word</option>
            </Select>
            <Select
              label="Classification"
              value={classificationFilter}
              onChange={(e) => setClassificationFilter(e.target.value)}
            >
              <option value="">Any</option>
              <option value="PUBLIC">Public</option>
              <option value="CONFIDENTIAL">Confidential</option>
              <option value="SECRET">Secret</option>
            </Select>
          </div>
        </Card>

        <div className="mt-6 flex items-center justify-between">
          <p className="text-body text-text">
            {results?.length ?? 0} result{results?.length === 1 ? '' : 's'}
          </p>
          <Button variant="secondary" size="sm">
            <Filter className="size-4 mr-2" aria-hidden="true" />
            Filters
          </Button>
        </div>

        <div className="mt-6 grid gap-4">
          {(results ?? []).map((doc) => (
            <Card key={doc.id} className="hover:bg-surface-hover cursor-pointer transition-colors group">
              <div className="flex flex-col gap-3">
                <div className="flex items-start gap-3">
                  <div className="shrink-0 p-2 rounded-control border border-border-input bg-surface-nav">
                    {TYPE_ICONS[doc.type] || <FileType className="size-5" aria-hidden="true" />}
                  </div>
                  <div className="flex-1">
                    <p className="text-body text-text font-medium group-hover:text-cyan">{doc.title}</p>
                    <Tag classification={doc.classification} />
                    <p className="text-small text-text-muted">
                      {doc.type} · {doc.caseNumber}
                    </p>
                    {doc.snippet && (
                      <p className="mt-2 text-small text-text-muted break-whitespace">
                        {doc.snippet}
                      </p>
                    )}
                  </div>
                </div>
                <HashText hash={doc.sha256 ?? ''} />
              </div>
            </Card>
          ))}
          {results && results.length === 0 && query && (
            <EmptyState
              icon={Search}
              title="No matching documents"
              description="Try adjusting your search terms or filters."
            />
          )}
        </div>
      </div>
    </div>
  )
}
