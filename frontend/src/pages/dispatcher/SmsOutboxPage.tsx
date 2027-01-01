import { Link } from 'react-router-dom'
import { dispatcherApi } from '../../api/dispatcher'
import { ConnectionNote } from '../../components/dispatcher/ConnectionNote'
import { ConsoleTabs } from '../../components/dispatcher/ConsoleTabs'
import { InboundSmsForm } from '../../components/dispatcher/InboundSmsForm'
import { PinGate } from '../../components/dispatcher/PinGate'
import { Layout } from '../../components/Layout'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import { Panel } from '../../components/ui'
import { usePolledQuery } from '../../hooks/usePolledQuery'
import type { SmsView } from '../../types/incident'
import { formatTime, PARTY_LABEL } from '../../utils/labels'

export function SmsOutboxPage() {
  return (
    <Layout wide title="Text messages" mock="no message is really sent or received">
      <PinGate>
        <ConsoleTabs />
        <div className="grid gap-5">
          <InboundSmsForm />
          <Messages />
        </div>
      </PinGate>
    </Layout>
  )
}

function Messages() {
  const { data, error, isError, dataUpdatedAt } = usePolledQuery(['sms'], dispatcherApi.sms)
  return (
    <Panel title="Simulated messages, newest first">
      {isError && <ConnectionNote error={error} updatedAt={dataUpdatedAt} />}
      {!data && !isError && <LoadingSpinner />}
      {data?.length === 0 && (
        <p className="text-sm text-slate-300">
          No messages yet. One appears when a volunteer gets an offer or a reporter gets a link.
        </p>
      )}
      <ul className="divide-y divide-slate-800">
        {data?.map((sms) => (
          <Message key={sms.id} sms={sms} />
        ))}
      </ul>
    </Panel>
  )
}

function Message({ sms }: { sms: SmsView }) {
  const person = [sms.party && PARTY_LABEL[sms.party], sms.phoneNumber].filter(Boolean).join(', ')
  return (
    <li className="grid gap-x-6 gap-y-1 py-3 text-sm sm:grid-cols-[14rem_1fr]">
      <div className="text-slate-300">
        <p className="font-medium text-slate-100">
          {sms.direction === 'OUTBOUND' ? 'To' : 'From'}: {person || 'unknown'}
        </p>
        <p className="tabular-nums">{formatTime(sms.createdAt)}</p>
        {sms.incidentId !== null && (
          <Link to={`/dispatcher/incidents/${sms.incidentId}`} className="text-sky-300 underline">
            Incident {sms.incidentId}
          </Link>
        )}
      </div>
      <div>
        <p className="break-words whitespace-pre-wrap">{sms.body}</p>
        {sms.linkPath && (
          <a
            href={sms.linkPath}
            target="_blank"
            rel="noreferrer"
            className="mt-1 inline-block text-sky-300 underline"
          >
            Open this link as the {sms.party ? PARTY_LABEL[sms.party].toLowerCase() : 'receiver'}
          </a>
        )}
      </div>
    </li>
  )
}
