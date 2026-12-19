import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Input } from '../../components/Input.jsx'
import { fieldErrorFor } from '../../api/errors.js'
import { updateProfile } from '../../api/users.js'
import { useToast } from '../../hooks/useToast.js'
import { formatRole } from '../../lib/formatters.js'
import { profileSchema } from '../../lib/validation.js'

export function AccountCard({ user, onUpdated }) {
  const { toast } = useToast()
  const [formError, setFormError] = useState(null)
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(profileSchema),
    defaultValues: { fullName: user?.fullName ?? '' },
  })

  async function onSubmit(values) {
    setFormError(null)
    try {
      const updated = await updateProfile({ fullName: values.fullName })
      await onUpdated?.()
      reset({ fullName: updated?.fullName ?? values.fullName })
      toast({ tone: 'success', title: 'Profile updated' })
    } catch (error) {
      const fieldMessage = fieldErrorFor(error, 'fullName')
      if (fieldMessage) {
        setError('fullName', { message: fieldMessage })
      } else {
        setFormError(error?.message || 'Unable to update your profile. Try again.')
      }
    }
  }

  return (
    <Card title="Account" description="Your name is shown on uploads, approvals and audit entries.">
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-3">
        {formError ? <Alert tone="error">{formError}</Alert> : null}
        <Input
          label="Full name"
          autoComplete="name"
          error={errors.fullName?.message}
          {...register('fullName')}
        />
        <Input label="Email" value={user?.email ?? ''} readOnly autoComplete="email" />
        <Input label="Role" value={formatRole(user?.role)} readOnly />
        <div className="flex justify-end">
          <Button type="submit" loading={isSubmitting}>
            Save changes
          </Button>
        </div>
      </form>
    </Card>
  )
}
