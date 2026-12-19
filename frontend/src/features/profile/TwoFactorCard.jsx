import { Card } from '../../components/Card.jsx'
import { Checkbox } from '../../components/Checkbox.jsx'

export function TwoFactorCard({ user }) {
  return (
    <Card title="Two-step verification" description="Add a second check when you sign in.">
      {/* TODO: allow toggling once the backend exposes an endpoint to update twoFactorEnabled. */}
      <Checkbox
        label="Require two-step verification"
        checked={Boolean(user?.twoFactorEnabled)}
        readOnly
        disabled
        hint="Two-step verification is managed by your administrator."
      />
    </Card>
  )
}
