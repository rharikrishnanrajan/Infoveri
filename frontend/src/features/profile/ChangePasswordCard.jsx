import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { PasswordInput } from '../../components/PasswordInput.jsx'
import { PasswordStrength } from '../../components/PasswordStrength.jsx'
import { changePassword } from '../../api/users.js'
import { useToast } from '../../hooks/useToast.js'
import { changePasswordSchema } from '../../lib/validation.js'

const FIELD_NAMES = ['currentPassword', 'newPassword', 'confirmNewPassword']

export function ChangePasswordCard() {
  const { toast } = useToast()
  const [formError, setFormError] = useState(null)
  const {
    register,
    handleSubmit,
    control,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmNewPassword: '' },
  })
  const newPassword = useWatch({ control, name: 'newPassword', defaultValue: '' })

  async function onSubmit(values) {
    setFormError(null)
    try {
      await changePassword({ currentPassword: values.currentPassword, newPassword: values.newPassword })
      reset()
      toast({ tone: 'success', title: 'Password changed', description: 'Use your new password next time you sign in.' })
    } catch (error) {
      let mapped = false
      for (const item of error?.fieldErrors ?? []) {
        if (FIELD_NAMES.includes(item.field)) {
          setError(item.field, { message: item.message })
          mapped = true
        }
      }
      if (!mapped) {
        if (/current password/i.test(error?.message ?? '')) {
          setError('currentPassword', { message: 'Current password is incorrect' })
        } else {
          setFormError(error?.message || 'Unable to change your password. Try again.')
        }
      }
    }
  }

  return (
    <Card title="Change password" description="Use at least 8 characters and do not reuse a password from another site.">
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-3">
        {formError ? <Alert tone="error">{formError}</Alert> : null}
        <PasswordInput
          label="Current password"
          autoComplete="current-password"
          error={errors.currentPassword?.message}
          {...register('currentPassword')}
        />
        <PasswordInput
          label="New password"
          autoComplete="new-password"
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />
        <PasswordStrength password={newPassword} />
        <PasswordInput
          label="Confirm new password"
          autoComplete="new-password"
          error={errors.confirmNewPassword?.message}
          {...register('confirmNewPassword')}
        />
        <div className="flex justify-end">
          <Button type="submit" loading={isSubmitting}>
            Change password
          </Button>
        </div>
      </form>
    </Card>
  )
}
