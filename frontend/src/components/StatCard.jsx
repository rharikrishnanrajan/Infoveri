import { Card } from './Card.jsx'
import { Skeleton } from './Skeleton.jsx'

export function StatCard({ label, value, isLoading = false }) {
  return (
    <Card padded={false} className="p-4 sm:p-5">
      <p className="text-body text-text-muted">{label}</p>
      {isLoading ? (
        <Skeleton className="mt-2 h-9 w-24" />
      ) : (
        <p className="mt-1 text-stat font-bold break-words text-text">{value}</p>
      )}
    </Card>
  )
}
