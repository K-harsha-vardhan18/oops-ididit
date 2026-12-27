import type { IncidentDetail } from '../../types/incident'
import { newestAnswer } from '../../utils/answers'
import {
  ANSWER_LABEL,
  BLOCKER_LABEL,
  formatTime,
  PARTY_LABEL,
  QUESTION_LABEL,
} from '../../utils/labels'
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
  const reporterWorse = detail.currentAnswers.flatMap((counts) => {
    const reporters = newestAnswer(detail.answers, counts.question, 'REPORTER')
    return reporters?.worse && !counts.worse && reporters.id > counts.id ? [reporters] : []
  })

  return (
    <>
      {/* Stays in view while scrolling, above the map controls. */}
      <div
        className="sticky top-0 mb-2 z-[1100] max-h-[45vh] space-y-2 overflow-y-auto"
        aria-live="assertive"
      >
        {summary.meetProblemAlert && (
          <Alert title="Meet was sent, but it is not safe to continue without checking">
            {detail.meetBlockers.map((blocker) => BLOCKER_LABEL[blocker]).join(' ')} The volunteer still
            sees Meet. Call them, and send Stay if needed.
          </Alert>
        )}
        {summary.reporterWorseAlert && (
          <Alert title="The reporter now gives a worse answer than the volunteer">
            {reporterWorse
              .map((a) => `${QUESTION_LABEL[a.question]} ${ANSWER_LABEL[a.value]}`)
              .join('. ')}
            . The volunteer&apos;s earlier answer still counts in the app. Call them.
          </Alert>
        )}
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
        {summary.noVolunteerAlert && (
          <Alert title="No volunteer has accepted">
            Everyone who was free has been asked at least once. The app asks those who did not answer
            again, a few times at most. Do not count on a volunteer.
          </Alert>
        )}
        {late && late.length > 0 && (
          <Alert title="Instruction not acknowledged">
            No &quot;Got it&quot; within the time limit from:{' '}
            {late.map((ack) => PARTY_LABEL[ack.party]).join(', ')}. Call them.
          </Alert>
        )}
      </div>
      <div className="mb-5 space-y-2">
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
    </>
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
