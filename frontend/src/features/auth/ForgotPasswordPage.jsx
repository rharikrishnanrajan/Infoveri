import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { ArrowLeft } from 'lucide-react'
import { AuthLayout } from '../../app/layouts/AuthLayout.jsx'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Input } from '../../components/Input.jsx'
import { forgotPassword } from '../../api/auth.js'
import { forgotPasswordSchema } from '../../lib/validation.js'

const CONFIRMATION =
  "If an account exists for that email address, we've sent a link to reset your password. The link expires in 30 minutes."

export default function ForgotPasswordPage() {
  const [sent, setSent] = useState(false)
  const [formError, setFormError] = useState(null)
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(forgotPasswordSchema),
    defaultValues: { email: '' },
  })

  async function onSubmit(values) {
    setFormError(null)
    try {
      await forgotPassword({ email: values.email })
      setSent(true)
    } catch (error) {
      if (error?.network) {
        setFormError(error.message || 'Unable to reach the server. Try again.')
      } else {
        setSent(true)
      }
    }
  }

  return (
    <AuthLayout>
      {sent ? (
        <Card padded={false} className="p-6 sm:p-8">
          <h1 className="text-card-title font-semibold text-text">Check your email</h1>
          <Alert tone="success" className="mt-4">
            {CONFIRMATION}
          </Alert>
          <Link
            to="/login"
            className="mt-5 inline-flex min-h-11 items-center gap-2 text-body font-semibold text-cyan hover:text-cyan-hover"
          >
            <ArrowLeft className="size-4" aria-hidden="true" />
            Back to sign in
          </Link>
        </Card>
      ) : (
        <Card padded={false} className="p-6 sm:p-8">
          <h1 className="text-card-title font-semibold text-text">Reset password</h1>
          <p className="mt-1 text-small text-text-muted">
            Enter your account email address and we will send you a link to set a new password.
          </p>

          <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-5 flex flex-col gap-3">
            {formError ? <Alert tone="error">{formError}</Alert> : null}
            <Input
              label="Email"
              type="email"
              autoComplete="email"
              placeholder="name@example.org"
              error={errors.email?.message}
              {...register('email')}
            />
            <Button type="submit" loading={isSubmitting} className="mt-1 w-full">
              Send reset link
            </Button>
          </form>

          <Link
            to="/login"
            className="mt-4 inline-flex min-h-11 items-center gap-2 text-body font-semibold text-cyan hover:text-cyan-hover"
          >
            <ArrowLeft className="size-4" aria-hidden="true" />
            Back to sign in
          </Link>
        </Card>
      )}
    </AuthLayout>
  )
}
