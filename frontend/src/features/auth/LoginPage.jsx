import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { FileCheck2, ScrollText, ShieldCheck } from 'lucide-react'
import { AuthLayout } from '../../app/layouts/AuthLayout.jsx'
import { LoadingScreen } from '../../app/layouts/LoadingScreen.jsx'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Input } from '../../components/Input.jsx'
import { LegalLinks } from '../../components/LegalLinks.jsx'
import { PasswordInput } from '../../components/PasswordInput.jsx'
import { useAuth } from '../../hooks/useAuth.js'
import { loginSchema } from '../../lib/validation.js'
import { resolveReturnPath } from './returnPath.js'

const HERO_FEATURES = [
  { icon: ShieldCheck, text: 'Role-based access per case' },
  { icon: FileCheck2, text: 'SHA-256 integrity checks and digital signatures' },
  { icon: ScrollText, text: 'Hash-chained audit log' },
]

function LoginHero() {
  return (
    <div className="max-w-xl">
      <p className="text-tag font-semibold tracking-[0.16em] text-cyan uppercase">Infoveri</p>
      <h1 className="mt-3 text-hero-mobile font-bold text-text md:mt-4 md:text-hero">
        Legal and investigation documents, protected end to end
      </h1>
      <p className="mt-4 hidden max-w-lg text-card-title text-text-muted md:block">
        Case files, versions, approvals and every action recorded on a verifiable audit trail.
      </p>
      <ul className="mt-8 hidden flex-col gap-3.5 md:flex">
        {HERO_FEATURES.map((feature) => {
          const Icon = feature.icon
          return (
            <li key={feature.text} className="flex items-start gap-3 text-body text-text">
              <Icon className="mt-0.5 size-5 shrink-0 text-cyan" aria-hidden="true" />
              <span>{feature.text}</span>
            </li>
          )
        })}
      </ul>
    </div>
  )
}

export default function LoginPage() {
  const { status, isAuthenticated, legalAccepted, login } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [formError, setFormError] = useState(null)
  const returnPath = resolveReturnPath(location.state?.from)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: { identifier: '', password: '' },
  })

  if (status === 'loading') return <LoadingScreen />

  if (isAuthenticated) {
    return (
      <Navigate
        to={legalAccepted ? returnPath : '/accept-terms'}
        replace
        state={legalAccepted ? undefined : { from: returnPath }}
      />
    )
  }

  async function onSubmit(values) {
    setFormError(null)
    try {
      const result = await login(values)
      if (result.legalAccepted) {
        navigate(returnPath, { replace: true })
      } else {
        navigate('/accept-terms', { replace: true, state: { from: returnPath } })
      }
    } catch (error) {
      setFormError(error?.message || 'Unable to sign in. Try again.')
    }
  }

  return (
    <AuthLayout variant="split" hero={<LoginHero />}>
      <Card padded={false} className="p-6 sm:p-8">
        <h2 className="text-card-title font-semibold text-text">Sign in</h2>
        <p className="mt-1 text-small text-text-muted">Use your work email address or badge ID.</p>

        <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-5 flex flex-col gap-3">
          {formError ? <Alert tone="error">{formError}</Alert> : null}

          <Input
            label="Email or badge ID"
            autoComplete="username"
            placeholder="name@example.org"
            error={errors.identifier?.message}
            {...register('identifier')}
          />
          <PasswordInput
            label="Password"
            autoComplete="current-password"
            error={errors.password?.message}
            {...register('password')}
          />

          <div className="-mt-1 flex justify-end">
            <Link to="/forgot-password" className="text-small font-semibold text-cyan hover:text-cyan-hover">
              Forgot password?
            </Link>
          </div>

          <Button type="submit" loading={isSubmitting} className="mt-1 w-full">
            Sign in
          </Button>
        </form>

        <p className="mt-4 text-center text-small text-text-muted">Access is logged and monitored.</p>
        <LegalLinks className="mt-3 justify-center" />
      </Card>
    </AuthLayout>
  )
}
