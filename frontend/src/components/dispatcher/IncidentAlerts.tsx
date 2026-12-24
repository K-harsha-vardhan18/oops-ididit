import type { IncidentDetail } from '../../types/incident'
import { formatTime, PARTY_LABEL } from '../../utils/labels'
import { Button } from '../ui'

interface IncidentAlertsProps {
  detail: IncidentDetail
  onWorseSeen: () => void
}

export function IncidentAlerts({ detail, onWorseSeen }: IncidentAlertsProps) {
  const { summary, victimWorseAt } = detail
  const late = detail.notices
    .reduce((a, b) => (a.id > b.id ? a : b), detail.notices[0])
    ?.acks.filter((ack) => ack.overdue)

  return (
    <div className="mb-5 space-y-2" aria-live="assertive">
      {summary.breathingAlert && (
        <Alert title="The victim may not be breathing">
          The breathing answer that counts is No or Not sure.
        </Alert>
      )}
      {summary.victimWorseAlert && (
        <Alert title="Victim is worse">
          Reported by the volunteer{victimWorseAt && ` at ${formatTime(victimWorseAt)}`}.
          <Button className="ml-3" onClick={onWorseSeen}>
            I have seen this
          </Button>
        </Alert>
      )}
      {late && late.length > 0 && (
        <Alert title="Instruction not acknowledged">
          No &quot;Got it&quot; within the time limit from:{' '}
          {late.map((ack) => PARTY_LABEL[ack.party]).join(', ')}. Call them.
        </Alert>
      )}
      {victimWorseAt && !summary.victimWorseAlert && (
        <p className="text-sm text-slate-300">
          The volunteer reported at {formatTime(victimWorseAt)} that the victim is worse.
        </p>
      )}
      {detail.spineInjuryAssumed && (
        <p className="rounded-md border border-amber-400 px-4 py-2 text-sm text-amber-100">
          Always assume that a neck or spine injury is possible.
        </p>
      )}
    </div>
  )
}

function Alert({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="rounded-md bg-red-700 px-4 py-3 text-white">
      <p className="text-lg font-bold">{title}</p>
      <div className="text-sm">{children}</div>
    </div>
  )
}
