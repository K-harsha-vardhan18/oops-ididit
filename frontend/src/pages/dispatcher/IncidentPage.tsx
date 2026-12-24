import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useParams } from 'react-router-dom'
import { getErrorMessage } from '../../api/client'
import { dispatcherApi } from '../../api/dispatcher'
import { AnswersPanel } from '../../components/dispatcher/AnswersPanel'
import { ConnectionNote } from '../../components/dispatcher/ConnectionNote'
import { ConsoleTabs } from '../../components/dispatcher/ConsoleTabs'
import { DecisionPanel } from '../../components/dispatcher/DecisionPanel'
import { IncidentActions } from '../../components/dispatcher/IncidentActions'
import { IncidentAlerts } from '../../components/dispatcher/IncidentAlerts'
import { NoticesPanel } from '../../components/dispatcher/NoticesPanel'
import { OptionsPanel } from '../../components/dispatcher/OptionsPanel'
import { PeoplePanel } from '../../components/dispatcher/PeoplePanel'
import { PinGate } from '../../components/dispatcher/PinGate'
import { ErrorAlert } from '../../components/ErrorAlert'
import { Layout } from '../../components/Layout'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import { usePolledQuery } from '../../hooks/usePolledQuery'
import type { IncidentDetail } from '../../types/incident'
import { formatTime, INCIDENT_LABEL, SEARCH_LABEL } from '../../utils/labels'

export function IncidentPage() {
  const id = Number(useParams().id)
  return (
    <Layout wide title={`Incident ${id}`} mock="not a real control room">
      <PinGate>
        <ConsoleTabs />
        <Incident key={id} id={id} />
      </PinGate>
    </Layout>
  )
}

function Incident({ id }: { id: number }) {
  const queryClient = useQueryClient()
  const queryKey = ['incident', id]
  const query = usePolledQuery(queryKey, () => dispatcherApi.get(id))
  const detail = query.data
  const closed = detail?.summary.status === 'COMPLETED' || detail?.summary.status === 'CANCELLED'
  const options = usePolledQuery(
    ['incident-options', id],
    () => dispatcherApi.options(id),
    Boolean(detail?.summary.location) && !closed,
  )

  /** Every request returns the new state, which is shown at once. */
  async function send(request: () => Promise<IncidentDetail>) {
    const next = await request()
    await queryClient.cancelQueries({ queryKey })
    queryClient.setQueryData(queryKey, next)
  }
  const action = useMutation({
    mutationFn: send,
    networkMode: 'always',
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['incident-options', id] }),
  })
  // Separate from `action`, so that it never blocks a button. A failure is tried again at the next poll.
  const seen = useMutation({ mutationFn: send, networkMode: 'always' })

  if (!detail) {
    return query.isError ? (
      <ErrorAlert message={getErrorMessage(query.error)} />
    ) : (
      <LoadingSpinner />
    )
  }
  const { summary } = detail

  return (
    <>
      {query.isError && <ConnectionNote error={query.error} updatedAt={query.dataUpdatedAt} />}
      <p className="mb-4 text-sm text-slate-300">
        {INCIDENT_LABEL[summary.status]}. Raised at {formatTime(summary.createdAt)}{' '}
        {summary.source === 'WEB' ? 'from the web page' : 'from a phone call'}.
        {!closed && ` Volunteer: ${SEARCH_LABEL[summary.volunteer].toLowerCase()}.`}
        {detail.cancelReason && ` Cancelled because: ${detail.cancelReason}`}
      </p>
      <IncidentAlerts
        detail={detail}
        onWorseSeen={() =>
          seen.mutate(() => dispatcherApi.seen(id, {
              answerIds: [],
              victimWorse: true,
              victimWorseAt: detail.victimWorseAt,
            }))
        }
      />
      <ErrorAlert message={action.isError ? getErrorMessage(action.error) : ''} />
      <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
        <div className="space-y-5">
          <AnswersPanel
            detail={detail}
            updatedAt={query.dataUpdatedAt}
            onSeen={(answerIds) => {
              if (!seen.isPending) {
                seen.mutate(() => dispatcherApi.seen(id, { answerIds, victimWorse: false }))
              }
            }}
          />
          <PeoplePanel detail={detail} />
          <NoticesPanel notices={detail.notices} />
        </div>
        <div className="space-y-5">
          <DecisionPanel
            detail={detail}
            options={options.isError ? undefined : options.data}
            busy={action.isPending}
            onInstruct={(request) => action.mutate(() => dispatcherApi.instruct(id, request))}
          />
          <OptionsPanel detail={detail} options={options.data} />
          {!closed && (
            <IncidentActions
              location={summary.location}
              busy={action.isPending}
              onLocation={(place) => action.mutate(() => dispatcherApi.setLocation(id, place))}
              onComplete={() => action.mutate(() => dispatcherApi.complete(id))}
              onCancel={(reason) => action.mutate(() => dispatcherApi.cancel(id, reason))}
            />
          )}
        </div>
      </div>
    </>
  )
}
