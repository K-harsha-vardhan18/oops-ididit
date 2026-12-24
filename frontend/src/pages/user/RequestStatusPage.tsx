import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { requestsApi } from '../../api/requests'
import { Layout } from '../../components/Layout'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import {
  StatusBadge,
  requestStatusVariant,
} from '../../components/StatusBadge'
import { RequestMap } from '../../components/RequestMap'
import type { RequestStatus } from '../../types'

const statusMessages: Record<RequestStatus, string> = {
  CREATED: 'Finding a volunteer…',
  ASSIGNED: 'Help is on the way!',
  UNASSIGNED: 'No volunteer available right now.',
  COMPLETED: 'Your request has been resolved.',
  CANCELLED: 'This request was cancelled.',
}

export function RequestStatusPage() {
  const { id } = useParams<{ id: string }>()
  const requestId = Number(id)

  const { data: request, isLoading } = useQuery({
    queryKey: ['request', requestId],
    queryFn: () => requestsApi.get(requestId),
    enabled: Number.isFinite(requestId),
    refetchInterval: (query) => {
      const status = query.state.data?.status
      if (
        status === 'ASSIGNED' ||
        status === 'COMPLETED' ||
        status === 'UNASSIGNED'
      ) {
        return false
      }
      return 5000
    },
  })

  if (isLoading || !request) {
    return (
      <Layout title="Request Status">
        <LoadingSpinner />
      </Layout>
    )
  }

  return (
    <Layout title="Request Status">
      <div className="mx-auto max-w-lg space-y-6">
        <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
          <div className="mb-4 flex items-center justify-between">
            <span className="text-sm text-slate-400">
              Request #{request.id}
            </span>
            <StatusBadge
              label={request.status}
              variant={requestStatusVariant(request.status)}
            />
          </div>

          <p className="mb-4 text-lg font-medium">
            {statusMessages[request.status]}
          </p>

          <dl className="space-y-2 text-sm">
            <div className="flex justify-between">
              <dt className="text-slate-400">Type</dt>
              <dd>{request.requestType.replace(/_/g, ' ')}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-400">Urgency</dt>
              <dd>{request.urgency}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-400">Nearest hub</dt>
              <dd>{request.hubName}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-slate-400">Submitted</dt>
              <dd>{new Date(request.createdAt).toLocaleString()}</dd>
            </div>
          </dl>
        </div>

        <RequestMap
          latitude={request.latitude}
          longitude={request.longitude}
          label="Your incident location"
        />

        <Link
          to="/user/request"
          className="block text-center text-sm text-sky-400 hover:text-sky-300"
        >
          Submit another request
        </Link>
      </div>
    </Layout>
  )
}
