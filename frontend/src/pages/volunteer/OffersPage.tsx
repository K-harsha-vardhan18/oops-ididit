import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { assignmentsApi } from '../../api/assignments'
import { volunteersApi } from '../../api/volunteers'
import { getErrorMessage } from '../../api/client'
import { Layout } from '../../components/Layout'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import { StatusBadge } from '../../components/StatusBadge'
import {
  clearSelectedVolunteerId,
  getSelectedVolunteerId,
} from '../../utils/volunteerSession'

export function OffersPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const volunteerId = getSelectedVolunteerId()
  const [error, setError] = useState('')

  const { data: volunteer, isLoading: loadingVolunteer } = useQuery({
    queryKey: ['volunteer', volunteerId],
    queryFn: () => volunteersApi.get(volunteerId!),
    enabled: volunteerId != null,
  })

  const { data: assignments, isLoading: loadingAssignments } = useQuery({
    queryKey: ['assignments'],
    queryFn: assignmentsApi.list,
    refetchInterval: 5000,
  })

  const acceptMutation = useMutation({
    mutationFn: assignmentsApi.accept,
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['assignments'] })
      navigate(`/volunteer/active/${data.id}`, { state: { acceptData: data } })
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  const rejectMutation = useMutation({
    mutationFn: assignmentsApi.reject,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assignments'] })
      setError('')
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  if (volunteerId == null) {
    return (
      <Layout title="Volunteer Offers">
        <p className="text-slate-400">No volunteer selected.</p>
        <Link to="/volunteer" className="text-sky-400 hover:text-sky-300">
          Select a profile
        </Link>
      </Layout>
    )
  }

  if (loadingVolunteer || loadingAssignments) {
    return (
      <Layout title="Volunteer Offers">
        <LoadingSpinner />
      </Layout>
    )
  }

  const pendingOffers =
    assignments?.filter(
      (a) => a.volunteerId === volunteerId && a.status === 'ASSIGNED',
    ) ?? []

  const activeAssignment = assignments?.find(
    (a) =>
      a.volunteerId === volunteerId &&
      (a.status === 'ACCEPTED' || a.status === 'ASSIGNED'),
  )

  return (
    <Layout title="Volunteer Offers">
      <div className="mb-4 flex items-center justify-between">
        <p className="text-sm text-slate-400">
          Signed in as <span className="text-white">{volunteer?.name}</span>
        </p>
        <button
          type="button"
          onClick={() => {
            clearSelectedVolunteerId()
            navigate('/volunteer')
          }}
          className="text-sm text-slate-400 hover:text-white"
        >
          Switch profile
        </button>
      </div>

      <ErrorAlert message={error} />

      {activeAssignment?.status === 'ACCEPTED' && (
        <div className="mb-6 rounded-xl border border-emerald-800 bg-emerald-950/30 p-4">
          <p className="mb-2 text-sm text-emerald-300">
            You have an active assignment
          </p>
          <Link
            to={`/volunteer/active/${activeAssignment.id}`}
            className="text-sm font-medium text-emerald-400 hover:text-emerald-300"
          >
            View on map →
          </Link>
        </div>
      )}

      {pendingOffers.length === 0 ? (
        <div className="rounded-xl border border-slate-800 bg-slate-900 p-8 text-center">
          <p className="text-slate-400">No pending offers right now.</p>
          <p className="mt-2 text-sm text-slate-500">
            New offers appear here automatically.
          </p>
        </div>
      ) : (
        <ul className="space-y-4">
          {pendingOffers.map((offer) => (
            <li
              key={offer.id}
              className="rounded-xl border border-slate-800 bg-slate-900 p-5"
            >
              <div className="mb-3 flex items-center justify-between">
                <p className="font-medium">Request #{offer.requestId}</p>
                <StatusBadge label={offer.status} variant="warning" />
              </div>
              <p className="mb-4 text-sm text-slate-400">
                Offered {new Date(offer.assignedAt).toLocaleString()}
              </p>
              <div className="flex gap-3">
                <button
                  type="button"
                  onClick={() => acceptMutation.mutate(offer.id)}
                  disabled={acceptMutation.isPending || rejectMutation.isPending}
                  className="flex-1 rounded-lg bg-emerald-600 py-2 text-sm font-medium hover:bg-emerald-500 disabled:opacity-50"
                >
                  Accept
                </button>
                <button
                  type="button"
                  onClick={() => rejectMutation.mutate(offer.id)}
                  disabled={acceptMutation.isPending || rejectMutation.isPending}
                  className="flex-1 rounded-lg border border-slate-700 py-2 text-sm hover:bg-slate-800 disabled:opacity-50"
                >
                  Reject
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Layout>
  )
}
