import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { getErrorMessage } from '../../api/client'
import { hubsApi } from '../../api/hubs'
import { volunteersApi } from '../../api/volunteers'
import { VolunteerForm, type VolunteerFormState } from '../../components/admin/VolunteerForm'
import { VolunteerList } from '../../components/admin/VolunteerList'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import type { Volunteer } from '../../types'

export function VolunteersPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<Volunteer | null>(null)
  /** Changes after each save or cancel, so the form starts fresh. */
  const [formNumber, setFormNumber] = useState(0)

  const volunteers = useQuery({ queryKey: ['volunteers'], queryFn: volunteersApi.list })
  const hubs = useQuery({ queryKey: ['hubs'], queryFn: hubsApi.list })
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['volunteers'] })

  const save = useMutation({
    mutationFn: (form: VolunteerFormState) => {
      if (editing) return volunteersApi.update(editing.id, form)
      const { status: _status, ...create } = form
      return volunteersApi.create(create)
    },
    onSuccess: () => {
      void refresh()
      openForm(null)
    },
  })
  const remove = useMutation({
    mutationFn: volunteersApi.delete,
    onSuccess: (_, id) => {
      void refresh()
      if (editing?.id === id) openForm(null)
    },
  })

  function openForm(volunteer: Volunteer | null) {
    setEditing(volunteer)
    setFormNumber((n) => n + 1)
    save.reset()
  }

  const failed = volunteers.error ?? hubs.error ?? remove.error

  return (
    <>
      <ErrorAlert message={failed ? getErrorMessage(failed) : ''} />
      <div className="grid gap-8 lg:grid-cols-2">
        <section>
          <h2 className="mb-4 text-lg font-semibold">
            {editing ? `Edit ${editing.name}` : 'Add a volunteer'}
          </h2>
          <VolunteerForm
            key={formNumber}
            volunteer={editing}
            hubs={hubs.data ?? []}
            saving={save.isPending}
            error={save.isError ? getErrorMessage(save.error) : ''}
            onSave={save.mutate}
            onCancel={() => openForm(null)}
          />
        </section>
        <section>
          <h2 className="mb-4 text-lg font-semibold">All volunteers</h2>
          {volunteers.isLoading && <LoadingSpinner />}
          {volunteers.data && (
            <VolunteerList
              volunteers={volunteers.data}
              onEdit={(volunteer) => {
                openForm(volunteer)
                window.scrollTo({ top: 0 })
              }}
              onDelete={(volunteer) => {
                if (confirm(`Delete volunteer "${volunteer.name}"?`)) remove.mutate(volunteer.id)
              }}
            />
          )}
        </section>
      </div>
    </>
  )
}
