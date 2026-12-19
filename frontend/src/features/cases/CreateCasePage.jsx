import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { Input } from '../../components/Input.jsx'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Select } from '../../components/Select.jsx'
import { Textarea } from '../../components/Textarea.jsx'
import { createCase } from '../../api/cases.js'
import { lookupUsers } from '../../api/users.js'
import { usePermissions } from '../../hooks/usePermissions.js'
import { useToast } from '../../hooks/useToast.js'
import { CLASSIFICATIONS } from '../../lib/constants.js'
import { formatRole } from '../../lib/formatters.js'
import { createCaseSchema } from '../../lib/validation.js'

const FIELD_NAMES = ['caseNumber', 'title', 'description', 'classification', 'leadOfficerId']

export default function CreateCasePage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { toast } = useToast()
  const { canCreateCase } = usePermissions()
  const [formError, setFormError] = useState(null)

  const lookupQuery = useQuery({
    queryKey: ['users', 'lookup'],
    queryFn: () => lookupUsers(),
    enabled: canCreateCase,
  })

  const {
    register,
    handleSubmit,
    setError,
    setFocus,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(createCaseSchema),
    defaultValues: {
      caseNumber: '',
      title: '',
      description: '',
      classification: '',
      leadOfficerId: '',
    },
  })

  if (!canCreateCase) {
    return <Navigate to="/403" replace />
  }

  async function onSubmit(values) {
    setFormError(null)
    try {
      const created = await createCase({
        caseNumber: values.caseNumber.trim(),
        title: values.title.trim(),
        description: values.description.trim(),
        classification: values.classification,
        leadOfficerId: values.leadOfficerId,
      })
      queryClient.invalidateQueries({ queryKey: ['cases'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
      toast({
        tone: 'success',
        title: 'Case created',
        description: `Case ${created?.caseNumber ?? values.caseNumber.trim()} is ready for documents and team members.`,
      })
      navigate(`/cases/${created.id}`)
    } catch (error) {
      if (error?.status === 409) {
        const message = /case number/i.test(error.message ?? '')
          ? error.message
          : 'A case with this case number already exists.'
        setError('caseNumber', { type: 'server', message })
        setFocus('caseNumber')
        return
      }
      let mapped = false
      for (const item of error?.fieldErrors ?? []) {
        if (FIELD_NAMES.includes(item.field)) {
          setError(item.field, { type: 'server', message: item.message })
          mapped = true
        }
      }
      if (!mapped) {
        if (error?.status === 403) {
          setFormError('You do not have permission to create cases.')
        } else {
          setFormError(error?.message || 'Unable to create the case. Try again.')
        }
      }
    }
  }

  const officers = Array.isArray(lookupQuery.data) ? lookupQuery.data : []

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title="Create case"
        subtitle="Set up a new case file and decide who can access it."
      />

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3 lg:items-start">
        <Card className="lg:col-span-2">
          <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-3">
            {formError ? <Alert tone="error">{formError}</Alert> : null}

            <Input
              label="Case number"
              placeholder="Unique reference for this case"
              autoComplete="off"
              error={errors.caseNumber?.message}
              {...register('caseNumber')}
            />
            <Input
              label="Case title"
              placeholder="Short descriptive title"
              autoComplete="off"
              error={errors.title?.message}
              {...register('title')}
            />
            <Textarea
              label="Description"
              placeholder="Summary of the case"
              rows={4}
              error={errors.description?.message}
              {...register('description')}
            />
            <Select
              label="Classification"
              error={errors.classification?.message}
              {...register('classification')}
            >
              <option value="">Select classification</option>
              {Object.values(CLASSIFICATIONS).map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </Select>
            <Select
              label="Lead officer"
              error={errors.leadOfficerId?.message}
              disabled={lookupQuery.isLoading || lookupQuery.isError}
              {...register('leadOfficerId')}
            >
              <option value="">
                {lookupQuery.isLoading ? 'Loading officers…' : 'Select lead officer'}
              </option>
              {officers.map((officer) => (
                <option key={officer.id} value={officer.id}>
                  {officer.fullName} — {formatRole(officer.role)}
                </option>
              ))}
            </Select>

            {lookupQuery.isError ? (
              <Alert tone="error">
                <p>Unable to load the list of officers.</p>
                <Button
                  variant="secondary"
                  size="sm"
                  className="mt-2"
                  onClick={() => lookupQuery.refetch()}
                  loading={lookupQuery.isFetching}
                >
                  Try again
                </Button>
              </Alert>
            ) : null}

            <div className="mt-1 flex flex-row gap-2">
              <Button type="submit" loading={isSubmitting} className="flex-1 sm:flex-none">
                Create case
              </Button>
              <Button
                variant="secondary"
                onClick={() => navigate('/cases')}
                disabled={isSubmitting}
                className="flex-1 sm:flex-none"
              >
                Cancel
              </Button>
            </div>
          </form>
        </Card>

        <Card title="Access">
          <p className="text-body text-text-muted">
            Only the lead officer can see this case until you add team members from the case page.
            Classification controls which roles can open its documents.
          </p>
        </Card>
      </div>
    </div>
  )
}
