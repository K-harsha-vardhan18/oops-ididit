import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { requestsApi } from '../../api/requests'
import { getErrorMessage } from '../../api/client'
import { Layout } from '../../components/Layout'
import { ErrorAlert } from '../../components/ErrorAlert'
import { useGeolocation } from '../../hooks/useGeolocation'
import type { HelpRequestCreate, Speciality, Urgency } from '../../types'
import { SPECIALITIES, URGENCIES } from '../../types'

export function RequestPage() {
  const navigate = useNavigate()
  const geo = useGeolocation()
  const [error, setError] = useState('')
  const [requestType, setRequestType] = useState<Speciality>('MEDICAL')
  const [urgency, setUrgency] = useState<Urgency>('HIGH')
  const [manualLat, setManualLat] = useState('')
  const [manualLon, setManualLon] = useState('')
  const [useManual, setUseManual] = useState(false)

  const createMutation = useMutation({
    mutationFn: requestsApi.create,
    onSuccess: (data) => navigate(`/user/status/${data.id}`),
    onError: (err) => setError(getErrorMessage(err)),
  })

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    setError('')

    let latitude: number
    let longitude: number

    if (useManual) {
      latitude = Number(manualLat)
      longitude = Number(manualLon)
      if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
        setError('Enter valid latitude and longitude')
        return
      }
    } else {
      if (geo.latitude == null || geo.longitude == null) {
        setError('Capture your location first or use manual entry')
        return
      }
      latitude = geo.latitude
      longitude = geo.longitude
    }

    const payload: HelpRequestCreate = {
      requestType,
      urgency,
      latitude,
      longitude,
    }
    createMutation.mutate(payload)
  }

  return (
    <Layout title="Request Help">
      <ErrorAlert message={error} />

      <form onSubmit={handleSubmit} className="mx-auto max-w-lg space-y-6">
        <div>
          <label className="mb-2 block text-sm text-slate-400">
            Request type
          </label>
          <select
            value={requestType}
            onChange={(e) => setRequestType(e.target.value as Speciality)}
            className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
          >
            {SPECIALITIES.map((s) => (
              <option key={s} value={s}>
                {s.replace(/_/g, ' ')}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="mb-2 block text-sm text-slate-400">Urgency</label>
          <select
            value={urgency}
            onChange={(e) => setUrgency(e.target.value as Urgency)}
            className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-2"
          >
            {URGENCIES.map((u) => (
              <option key={u} value={u}>
                {u}
              </option>
            ))}
          </select>
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-900 p-4">
          <div className="mb-3 flex items-center justify-between">
            <p className="text-sm font-medium">Location (captured once)</p>
            <label className="flex items-center gap-2 text-xs text-slate-400">
              <input
                type="checkbox"
                checked={useManual}
                onChange={(e) => setUseManual(e.target.checked)}
              />
              Manual entry
            </label>
          </div>

          {useManual ? (
            <div className="grid grid-cols-2 gap-3">
              <input
                placeholder="Latitude"
                value={manualLat}
                onChange={(e) => setManualLat(e.target.value)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm"
              />
              <input
                placeholder="Longitude"
                value={manualLon}
                onChange={(e) => setManualLon(e.target.value)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm"
              />
            </div>
          ) : (
            <>
              <button
                type="button"
                onClick={geo.capture}
                disabled={geo.loading}
                className="mb-3 w-full rounded-lg bg-slate-800 px-4 py-2 text-sm hover:bg-slate-700 disabled:opacity-50"
              >
                {geo.loading ? 'Getting location…' : 'Use my location'}
              </button>
              {geo.error && (
                <p className="mb-2 text-sm text-red-400">{geo.error}</p>
              )}
              {geo.latitude != null && geo.longitude != null && (
                <p className="text-sm text-slate-400">
                  {geo.latitude.toFixed(6)}, {geo.longitude.toFixed(6)}
                </p>
              )}
            </>
          )}
        </div>

        <button
          type="submit"
          disabled={createMutation.isPending}
          className="w-full rounded-lg bg-red-600 py-3 font-semibold hover:bg-red-500 disabled:opacity-50"
        >
          {createMutation.isPending ? 'Submitting…' : 'Submit Request'}
        </button>
      </form>
    </Layout>
  )
}
