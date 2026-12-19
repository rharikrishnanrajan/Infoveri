import { useState } from 'react'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { listCaseDocuments } from '../../api/cases.js'
import { getChainOfCustody } from '../../api/documents.js'
import { useToast } from '../../hooks/useToast.js'
import { downloadText } from '../../lib/download.js'

const EXPORT_PAGE_SIZE = 100

async function fetchAllCaseDocuments(caseId) {
  const documents = []
  let page = 0
  let totalPages = 1
  while (page < totalPages) {
    const response = await listCaseDocuments(caseId, { page, size: EXPORT_PAGE_SIZE })
    documents.push(...(response?.content ?? []))
    totalPages = Number.isFinite(response?.totalPages) ? response.totalPages : 0
    page += 1
  }
  return documents
}

function filenamePart(value) {
  const cleaned = String(value ?? 'case')
    .replace(/[^a-z0-9._-]+/gi, '-')
    .replace(/^-+|-+$/g, '')
  return cleaned || 'case'
}

export function ChainOfCustodyCard({ caseData }) {
  const { toast } = useToast()
  const [exporting, setExporting] = useState(false)

  async function handleExport() {
    if (exporting) return
    setExporting(true)
    try {
      const documents = await fetchAllCaseDocuments(caseData.id)
      if (documents.length === 0) {
        toast({
          tone: 'info',
          title: 'No documents to export',
          description: 'Add documents to this case before exporting its chain of custody.',
        })
        return
      }

      const timelines = await Promise.all(
        documents.map(async (document) => ({
          documentId: document.id,
          title: document.title,
          docType: document.docType,
          currentVersionNo: document.currentVersionNo ?? null,
          sha256: document.sha256 ?? null,
          events: await getChainOfCustody(document.id),
        })),
      )

      const report = {
        exportedAt: new Date().toISOString(),
        case: {
          id: caseData.id,
          caseNumber: caseData.caseNumber,
          title: caseData.title,
          status: caseData.status,
          classification: caseData.classification,
        },
        documents: timelines,
      }

      downloadText(
        JSON.stringify(report, null, 2),
        `${filenamePart(caseData.caseNumber)}-chain-of-custody.json`,
        'application/json',
      )
      toast({
        tone: 'success',
        title: 'Custody report exported',
        description: `${documents.length} document${documents.length === 1 ? '' : 's'} included.`,
      })
    } catch (error) {
      toast({
        tone: 'error',
        title: 'Unable to export report',
        description: error?.message || 'Try again.',
      })
    } finally {
      setExporting(false)
    }
  }

  return (
    <Card
      title="Chain of custody"
      description="Every view, download and signature on this case is recorded in the audit log. Export the custody timeline for each document as a JSON report."
    >
      <Button onClick={handleExport} loading={exporting} className="w-full sm:w-auto">
        Export report
      </Button>
    </Card>
  )
}
