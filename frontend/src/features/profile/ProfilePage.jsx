import { LegalLinks } from '../../components/LegalLinks.jsx'
import { PageHeader } from '../../components/PageHeader.jsx'
import { useAuth } from '../../hooks/useAuth.js'
import { AccountCard } from './AccountCard.jsx'
import { ChangePasswordCard } from './ChangePasswordCard.jsx'
import { SigningKeyCard } from './SigningKeyCard.jsx'
import { TwoFactorCard } from './TwoFactorCard.jsx'

export default function ProfilePage() {
  const { user, refreshUser } = useAuth()

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title="Profile and security"
        subtitle="Manage your account details, password and digital signing key."
      />

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2 lg:items-start">
        <div className="flex flex-col gap-4">
          <AccountCard user={user} onUpdated={refreshUser} />
          <ChangePasswordCard />
        </div>
        <div className="flex flex-col gap-4">
          <SigningKeyCard user={user} onUserUpdated={refreshUser} />
          <TwoFactorCard user={user} />
          <LegalLinks fullLabels newTab className="px-1" />
        </div>
      </div>
    </div>
  )
}
