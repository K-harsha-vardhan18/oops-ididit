import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { assignmentsApi } from '../../api/assignments'
import { requestsApi } from '../../api/requests'
import { getErrorMessage } from '../../api/client'
import { Layout } from '../../components/Layout'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import { RequestMap } from '../../components/RequestMap'
import { StatusBadge } from '../../components/StatusBadge'
import type { AssignmentAcceptResponse } from '../../types'

export function ActiveAssignmentPage() {
  const { id } = useParams<{ id: string }>()
  const assignmentId = Number(id)
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const location = useLocation()
  const acceptFromNav = location.state?.acceptData as
    | AssignmentAcceptResponse
    | undefined
  const [error, setError] = useState('')

  const { data: assignment, isLoading: loadingAssignment } = useQuery({
    queryKey: ['assignment', assignmentId],
    queryFn: () => assignmentsApi.get(assignmentId),
    enabled: Number.isFinite(assignmentId),
  })

  const { data: request, isLoading: loadingRequest } = useQuery({
    queryKey: ['request', assignment?.requestId],
    queryFn: () => requestsApi.get(assignment!.requestId),
    enabled: assignment?.requestId != null && !acceptFromNav,
  })

  const completeMutation = useMutation({
    mutationFn: () => assignmentsApi.complete(assignmentId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assignments'] })
      navigate('/volunteer/offers')
    },
    onError: (err) => setError(getErrorMessage(err)),
  })

  if (loadingAssignment || !assignment) {
    return (
      <Layout title="Active Assignment">
        <LoadingSpinner />
      </Layout>
    )
  }

  if (assignment.status !== 'ACCEPTED') {
    return (
      <Layout title="Active Assignment">
        <p className="text-slate-400">
          This assignment is not active (status: {assignment.status}).
        </p>
        <Link
          to="/volunteer/offers"
          className="mt-4 inline-block text-sky-400 hover:text-sky-300"
        >
          Back to offers
        </Link>
      </Layout>
    )
  }

  const latitude = acceptFromNav?.latitude ?? request?.latitude
  const longitude = acceptFromNav?.longitude ?? request?.longitude
  const requestType = acceptFromNav?.requestType ?? request?.requestType
  const urgency = acceptFromNav?.urgency ?? request?.urgency

  if (!acceptFromNav && loadingRequest) {
    return (
      <Layout title="Active Assignment">
        <LoadingSpinner />
      </Layout>
    )
  }

  return (
    <Layout title="Active Assignment">
      <ErrorAlert message={error} />

      <div className="space-y-6">
        <div className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <div className="mb-3 flex items-center justify-between">
            <p className="font-medium">Request #{assignment.requestId}</p>
            <StatusBadge label={assignment.status} variant="success" />
          </div>
          {requestType && urgency && (
            <dl className="space-y-1 text-sm">
              <div className="flex justify-between">
                <dt className="text-slate-400">Type</dt>
                <dd>{requestType.replace(/_/g, ' ')}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-400">Urgency</dt>
                <dd>{urgency}</dd>
              </div>
              {latitude != null && longitude != null && (
                <div className="flex justify-between">
                  <dt className="text-slate-400">Coordinates</dt>
                  <dd>
                    {latitude.toFixed(5)}, {longitude.toFixed(5)}
                  </dd>
                </div>
              )}
            </dl>
          )}
        </div>

        {latitude != null && longitude != null ? (
          <RequestMap
            latitude={latitude}
            longitude={longitude}
            label="Incident location (fixed pin)"
            height="400px"
          />
        ) : (
          <p className="text-slate-500">Location unavailable.</p>
        )}

        <button
          type="button"
          onClick={() => completeMutation.mutate()}
          disabled={completeMutation.isPending}
          className="w-full rounded-lg bg-emerald-600 py-3 font-semibold hover:bg-emerald-500 disabled:opacity-50"
        >
          {completeMutation.isPending ? 'Completing…' : 'Mark Complete'}
        </button>

        <Link
          to="/volunteer/offers"
          className="block text-center text-sm text-slate-400 hover:text-white"
        >
          Back to offers
        </Link>
      </div>
    </Layout>
  )
}
