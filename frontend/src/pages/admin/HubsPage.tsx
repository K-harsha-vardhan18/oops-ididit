import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { hubsApi } from '../../api/hubs'
import { getErrorMessage } from '../../api/client'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import type { Hub, HubRequest } from '../../types'

const emptyForm: HubRequest = { name: '', latitude: 0, longitude: 0 }

export function HubsPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState<HubRequest>(emptyForm)
  const [editing, setEditing] = useState<Hub | null>(null)
  const [error, setError] = useState('')

  const { data: hubs, isLoading } = useQuery({
    queryKey: ['hubs'],
    queryFn: hubsApi.list,
  })

  const saveMutation = useMutation({
    mutationFn: (payload: { id?: number; data: HubRequest }) =>
      payload.id
        ? hubsApi.update(payload.id, payload.data)
        : hubsApi.create(payload.data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['hubs'] })
      setForm(emptyForm)
      setEditing(null)
      setError('')
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  const deleteMutation = useMutation({
    mutationFn: hubsApi.delete,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['hubs'] })
      setError('')
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    saveMutation.mutate({ id: editing?.id, data: form })
  }

  function startEdit(hub: Hub) {
    setEditing(hub)
    setForm({
      name: hub.name,
      latitude: hub.latitude,
      longitude: hub.longitude,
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
    <div className="space-y-6">
      <ErrorAlert message={error} />
      <div className="grid gap-8 lg:grid-cols-2">
      <section>
        <h2 className="mb-4 text-lg font-semibold">
          {editing ? 'Edit Hub' : 'Create Hub'}
        </h2>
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
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="mb-1 block text-sm text-slate-400">
                Latitude
              </label>
              <input
                required
                type="number"
                step="any"
                value={form.latitude || ''}
                onChange={(e) =>
                  setForm({ ...form, latitude: Number(e.target.value) })
                }
                className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
              />
            </div>
            <div>
              <label className="mb-1 block text-sm text-slate-400">
                Longitude
              </label>
              <input
                required
                type="number"
                step="any"
                value={form.longitude || ''}
                onChange={(e) =>
                  setForm({ ...form, longitude: Number(e.target.value) })
                }
                className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
              />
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
        <h2 className="mb-4 text-lg font-semibold">All Hubs</h2>
        {!hubs?.length ? (
          <p className="text-sm text-slate-500">No hubs yet.</p>
        ) : (
          <ul className="space-y-3">
            {hubs.map((hub) => (
              <li
                key={hub.id}
                className="flex items-start justify-between rounded-xl border border-slate-800 bg-slate-900 p-4"
              >
                <div>
                  <p className="font-medium">{hub.name}</p>
                  <p className="text-sm text-slate-400">
                    {hub.latitude.toFixed(4)}, {hub.longitude.toFixed(4)}
                  </p>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => startEdit(hub)}
                    className="text-sm text-sky-400 hover:text-sky-300"
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      if (confirm(`Delete hub "${hub.name}"?`)) {
                        deleteMutation.mutate(hub.id)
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
    </div>
  )
}
