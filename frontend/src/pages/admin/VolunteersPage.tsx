import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { volunteersApi } from '../../api/volunteers'
import { hubsApi } from '../../api/hubs'
import { getErrorMessage } from '../../api/client'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import {
  StatusBadge,
  volunteerStatusVariant,
} from '../../components/StatusBadge'
import type {
  Speciality,
  Volunteer,
  VolunteerRequest,
  VolunteerStatus,
  VolunteerUpdateRequest,
} from '../../types'
import { SPECIALITIES, VOLUNTEER_STATUSES } from '../../types'

type FormState = VolunteerRequest & { status: VolunteerStatus }

const emptyForm: FormState = {
  name: '',
  phoneNumber: '',
  hubId: 0,
  specialities: [],
  status: 'AVAILABLE',
}

export function VolunteersPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState<FormState>(emptyForm)
  const [editing, setEditing] = useState<Volunteer | null>(null)
  const [error, setError] = useState('')

  const { data: volunteers, isLoading } = useQuery({
    queryKey: ['volunteers'],
    queryFn: volunteersApi.list,
  })

  const { data: hubs } = useQuery({
    queryKey: ['hubs'],
    queryFn: hubsApi.list,
  })

  const saveMutation = useMutation({
    mutationFn: (payload: { id?: number; data: FormState }) => {
      if (payload.id) {
        const update: VolunteerUpdateRequest = {
          name: payload.data.name,
          phoneNumber: payload.data.phoneNumber,
          status: payload.data.status,
          hubId: payload.data.hubId,
          specialities: payload.data.specialities,
        }
        return volunteersApi.update(payload.id, update)
      }
      const create: VolunteerRequest = {
        name: payload.data.name,
        phoneNumber: payload.data.phoneNumber,
        hubId: payload.data.hubId,
        specialities: payload.data.specialities,
      }
      return volunteersApi.create(create)
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['volunteers'] })
      setForm(emptyForm)
      setEditing(null)
      setError('')
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  const deleteMutation = useMutation({
    mutationFn: volunteersApi.delete,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['volunteers'] }),
    onError: (err) => setError(getErrorMessage(err)),
  })

  function toggleSpeciality(spec: Speciality) {
    setForm((prev) => ({
      ...prev,
      specialities: prev.specialities.includes(spec)
        ? prev.specialities.filter((s) => s !== spec)
        : [...prev.specialities, spec],
    }))
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!form.specialities.length) {
      setError('Select at least one speciality')
      return
    }
    if (!form.hubId) {
      setError('Select a hub')
      return
    }
    if (!/^\d{10}$/.test(form.phoneNumber)) {
      setError('Phone number must be exactly 10 digits')
      return
    }
    saveMutation.mutate({ id: editing?.id, data: form })
  }

  function startEdit(volunteer: Volunteer) {
    setEditing(volunteer)
    setForm({
      name: volunteer.name,
      phoneNumber: volunteer.phoneNumber,
      hubId: volunteer.hubId,
      specialities: [...volunteer.specialities],
      status: volunteer.status,
    })
    setError('')
  }

  function cancelEdit() {
    setEditing(null)
    setForm(emptyForm)
    setError('')
  }

  if (isLoading) return <LoadingSpinner />

  return (
    <div className="grid gap-8 lg:grid-cols-2">
      <section>
        <h2 className="mb-4 text-lg font-semibold">
          {editing ? 'Edit Volunteer' : 'Create Volunteer'}
        </h2>
        <ErrorAlert message={error} />
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-sm text-slate-400">Name</label>
            <input
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
            />
          </div>
          <div>
            <label className="mb-1 block text-sm text-slate-400">Phone</label>
            <input
              required
              type="tel"
              inputMode="numeric"
              pattern="\d{10}"
              maxLength={10}
              title="Enter a 10-digit phone number"
              placeholder="9876543210"
              value={form.phoneNumber}
              onChange={(e) =>
                setForm({
                  ...form,
                  phoneNumber: e.target.value.replace(/\D/g, '').slice(0, 10),
                })
              }
              className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
            />
          </div>
          <div>
            <label className="mb-1 block text-sm text-slate-400">Hub</label>
            <select
              required
              value={form.hubId || ''}
              onChange={(e) =>
                setForm({ ...form, hubId: Number(e.target.value) })
              }
              className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
            >
              <option value="">Select hub</option>
              {hubs?.map((hub) => (
                <option key={hub.id} value={hub.id}>
                  {hub.name}
                </option>
              ))}
            </select>
          </div>
          {editing && (
            <div>
              <label className="mb-1 block text-sm text-slate-400">
                Status
              </label>
              <select
                value={form.status}
                onChange={(e) =>
                  setForm({
                    ...form,
                    status: e.target.value as VolunteerStatus,
                  })
                }
                className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
              >
                {VOLUNTEER_STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
          )}
          <div>
            <label className="mb-2 block text-sm text-slate-400">
              Specialities
            </label>
            <div className="flex flex-wrap gap-2">
              {SPECIALITIES.map((spec) => (
                <label
                  key={spec}
                  className={`cursor-pointer rounded-lg border px-3 py-1.5 text-sm ${
                    form.specialities.includes(spec)
                      ? 'border-sky-600 bg-sky-950 text-sky-300'
                      : 'border-slate-700 text-slate-400'
                  }`}
                >
                  <input
                    type="checkbox"
                    className="sr-only"
                    checked={form.specialities.includes(spec)}
                    onChange={() => toggleSpeciality(spec)}
                  />
                  {spec.replace(/_/g, ' ')}
                </label>
              ))}
            </div>
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={saveMutation.isPending}
              className="rounded-lg bg-sky-600 px-4 py-2 text-sm font-medium hover:bg-sky-500 disabled:opacity-50"
            >
              {editing ? 'Update' : 'Create'}
            </button>
            {editing && (
              <button
                type="button"
                onClick={cancelEdit}
                className="rounded-lg border border-slate-700 px-4 py-2 text-sm hover:bg-slate-800"
              >
                Cancel
              </button>
            )}
          </div>
        </form>
      </section>

      <section>
        <h2 className="mb-4 text-lg font-semibold">All Volunteers</h2>
        {!volunteers?.length ? (
          <p className="text-sm text-slate-500">No volunteers yet.</p>
        ) : (
          <ul className="space-y-3">
            {volunteers.map((v) => (
              <li
                key={v.id}
                className="rounded-xl border border-slate-800 bg-slate-900 p-4"
              >
                <div className="mb-2 flex items-start justify-between">
                  <div>
                    <p className="font-medium">{v.name}</p>
                    <p className="text-sm text-slate-400">{v.phoneNumber}</p>
                    <p className="text-sm text-slate-500">{v.hubName}</p>
                  </div>
                  <StatusBadge
                    label={v.status}
                    variant={volunteerStatusVariant(v.status)}
                  />
                </div>
                <p className="mb-3 text-xs text-slate-500">
                  {v.specialities.join(', ')}
                </p>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => startEdit(v)}
                    className="text-sm text-sky-400 hover:text-sky-300"
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      if (confirm(`Delete volunteer "${v.name}"?`)) {
                        deleteMutation.mutate(v.id)
                      }
                    }}
                    className="text-sm text-red-400 hover:text-red-300"
                  >
                    Delete
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}
