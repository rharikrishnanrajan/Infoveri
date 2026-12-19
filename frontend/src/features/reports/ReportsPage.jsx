import { useState } from 'react'
import { FileText, ShieldCheck, Link, Lock } from 'lucide-react'
import { getAuditCsv } from '../../api/reports.js'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Card } from '../../components/Card.jsx'
import { Button } from '../../components/Button.jsx'
import { Select } from '../../components/Select.jsx'

const REPORTS = [
  {
    id: 'audit',
    title: 'Audit report',
    description: 'Export the full audit trail for a period, filtered by user, action or case.',
    icon: <FileText className="size-5" aria-hidden="true" />,
  },
  {
    id: 'custody',
    title: 'Chain of custody',
    description: 'Export the custody timeline for a document, showing every access and transfer.',
    icon: <Link className="size-5" aria-hidden="true" />,
  },
  {
    id: 'integrity',
    title: 'Integrity summary',
    description: 'Export SHA-256 verification results for all documents in a period.',
    icon: <ShieldCheck className="size-5" aria-hidden="true" />,
  },
  {
    id: 'access',
    title: 'Access report',
    description: 'Export document access events, including shares and approvals, for a period.',
    icon: <Lock className="size-5" aria-hidden="true" />,
  },
]

const PERIODS = ['7 days', '30 days', '90 days', '1 year', 'Custom range']

export default function ReportsPage() {
  const [period, setPeriod] = useState('30 days')

  const handleExport = (id) => {
    switch (id) {
      case 'audit':
        getAuditCsv().then((blob) => {
          const url = URL.createObjectURL(blob)
          const link = document.createElement('a')
          link.href = url
          link.download = 'audit-report.csv'
          document.body.appendChild(link)
          link.click()
          document.body.removeChild(link)
          URL.revokeObjectURL(url)
        })
        break
      default:
        alert(`Export for "${id}" is not yet implemented.`)
    }
  }

  return (
    <div className="flex min-h-screen flex-col">
      <PageHeader title="Reports" subtitle="Export audit, custody, integrity and access reports." />

      <div className="mx-auto w-full max-w-6xl px-4 py-6 md:px-10 md:py-8">
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
          {REPORTS.map((report) => (
            <Card key={report.id} className="border border-border hover:border-cyan/50 transition-colors">
              <div className="flex items-start gap-3 mb-4">
                <div className="p-2 rounded-full bg-surface-nav">
                  {report.icon}
                </div>
                <Button size="sm" variant="secondary" onClick={() => handleExport(report.id)}>
                  Export
                </Button>
              </div>
              <p className="text-body text-text font-medium">{report.title}</p>
              <p className="mt-2 text-small text-text-muted">{report.description}</p>
              <div className="mt-4 pt-3 border-t border-divider">
                <Select value={period} onChange={(e) => setPeriod(e.target.value)} className="w-full">
                  {PERIODS.map((p) => (
                    <option key={p} value={p}>
                      {p}
                    </option>
                  ))}
                </Select>
              </div>
            </Card>
          ))}
        </div>
      </div>
    </div>
  )
}
