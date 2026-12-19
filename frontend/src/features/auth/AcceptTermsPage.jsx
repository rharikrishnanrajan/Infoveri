import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Checkbox } from '../../components/Checkbox.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'
import { AuthLayout } from '../../app/layouts/AuthLayout.jsx'
import { getLegalStatus, acceptLegal } from '../../api/legal.js'
import { useAuth } from '../../hooks/useAuth.js'
import { useToast } from '../../hooks/useToast.js'
import { resolveReturnPath } from './returnPath.js'

export default function AcceptTermsPage() {
  const { refreshLegalStatus, logout } = useAuth()
  const { toast } = useToast()
  const location = useLocation()
  const navigate = useNavigate()
  const [agreed, setAgreed] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState(null)

  const { data: legal, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['legal', 'status'],
    queryFn: getLegalStatus,
    retry: false,
  })

  async function handleContinue() {
    if (!agreed || !legal || submitting) return
    setSubmitting(true)
    setSubmitError(null)
    try {
      await acceptLegal({ termsVersion: legal.termsVersion, privacyVersion: legal.privacyVersion })
      await refreshLegalStatus()
      toast({ tone: 'success', title: 'Terms accepted', description: 'You can now use Infoveri.' })
      navigate(resolveReturnPath(location.state?.from), { replace: true })
    } catch (err) {
      setSubmitError(err?.message || 'Unable to record your acceptance. Try again.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout>
      <Card padded={false} className="p-6 sm:p-8">
        <h1 className="text-page-title-mobile font-bold text-text">Before you continue</h1>

        {isLoading ? (
          <div className="mt-4 flex flex-col gap-3">
            <Skeleton className="h-4 w-full" />
            <Skeleton className="h-4 w-5/6" />
            <Skeleton className="h-4 w-2/3" />
            <Skeleton className="mt-3 h-5 w-full" />
            <Skeleton className="h-11 w-full" />
          </div>
        ) : null}

        {isError ? (
          <div className="mt-4 flex flex-col gap-3">
            <Alert tone="error">
              {error?.message || 'Unable to load the current legal document versions.'}
            </Alert>
            <Button variant="secondary" onClick={() => refetch()}>
              Try again
            </Button>
          </div>
        ) : null}

        {!isLoading && !isError && legal ? (
          <>
            <div className="mt-3 flex flex-col gap-2 text-body text-text-muted">
              <p>Infoveri keeps legal and investigation records for your organization.</p>
              <p>Review the documents below before you continue.</p>
            </div>

            <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1">
              <a
                href="/terms"
                target="_blank"
                rel="noreferrer"
                className="text-body font-semibold text-cyan underline underline-offset-2 hover:text-cyan-hover"
              >
                Terms and Conditions
              </a>
              <a
                href="/privacy"
                target="_blank"
                rel="noreferrer"
                className="text-body font-semibold text-cyan underline underline-offset-2 hover:text-cyan-hover"
              >
                Privacy Policy
              </a>
            </div>

            <p className="mt-2 text-small text-text-faint">
              Version {legal.termsVersion} (Terms) · Version {legal.privacyVersion} (Privacy)
            </p>

            {submitError ? (
              <Alert tone="error" className="mt-4">
                {submitError}
              </Alert>
            ) : null}

            <div className="mt-5">
              <Checkbox
                label="I have read and agree to the Terms and Conditions and the Privacy Policy"
                checked={agreed}
                onChange={(event) => setAgreed(event.target.checked)}
                disabled={submitting}
              />
            </div>

            <Button
              onClick={handleContinue}
              disabled={!agreed}
              loading={submitting}
              className="mt-5 w-full"
            >
              Continue
            </Button>

            <div className="mt-4 text-center">
              <button
                type="button"
                onClick={logout}
                className="min-h-11 text-small font-semibold text-text-muted hover:text-text"
              >
                Log out
              </button>
            </div>
          </>
        ) : null}
      </Card>
    </AuthLayout>
  )
}
