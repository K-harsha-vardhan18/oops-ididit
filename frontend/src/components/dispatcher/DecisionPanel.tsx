import { useState } from 'react'
import type {
  IncidentDetail,
  InstructionRequest,
  OptionsView,
} from '../../types/incident'
import { BLOCKER_LABEL, REASON_LABEL } from '../../utils/labels'
import { Button, Panel } from '../ui'
import { MeetConfirm } from './MeetConfirm'

interface DecisionPanelProps {
  detail: IncidentDetail
  options: OptionsView | undefined
  busy: boolean
  onInstruct: (request: InstructionRequest) => void
}

/** The dispatcher decides here. Nothing is chosen in advance. */
export function DecisionPanel({ detail, options, busy, onInstruct }: DecisionPanelProps) {
  const [confirming, setConfirming] = useState(false)
  const { meetBlockers, summary } = detail
  const comparison = options?.comparison
  const closed = summary.status === 'COMPLETED' || summary.status === 'CANCELLED'
  // Without the times on screen there is nothing to base a Meet decision on.
  const meetReady = meetBlockers.length === 0 && Boolean(comparison?.meet)
  const current = summary.instruction === 'MEET' ? 'Meet' : 'Stay'

  // Notices are newest first. Another dispatcher may have sent one while this one was confirming.
  const noticeId = detail.notices[0]?.id

  // If anything the dispatcher confirmed changes, the confirm step starts again with empty boxes.
  const confirmKey = JSON.stringify([
    detail.currentAnswers.map((a) => a.id),
    detail.activeOffer?.id,
    noticeId,
    detail.victimWorseAt,
    comparison?.meet?.meetingPoint?.nodeId,
    comparison?.meetSuggested,
  ])

  return (
    <Panel
      title="Instruction"
      aside={
        <span className="text-sm">
          Now: <strong>{current}</strong>
        </span>
      }
    >
      <div className="flex flex-wrap gap-3">
        <Button
          size="large"
          disabled={busy || closed}
          onClick={() => {
            setConfirming(false)
            onInstruct({ instruction: 'STAY', confirmed: false, answersConfirmedByVoice: false })
          }}
        >
          Send Stay
        </Button>
        <Button
          size="large"
          disabled={busy || !meetReady}
          aria-expanded={confirming && meetReady}
          onClick={() => setConfirming(true)}
        >
          Meet…
        </Button>
      </div>

      {meetBlockers.length > 0 && (
        <Reasons title="Meet is not possible:">
          {(closed ? (['INCIDENT_CLOSED'] as const) : meetBlockers).map((b) => BLOCKER_LABEL[b])}
        </Reasons>
      )}
      {meetBlockers.length === 0 && !comparison && (
        <Reasons title="Meet is not possible:">{['The times are not available right now.']}</Reasons>
      )}
      {!closed && comparison && !comparison.meetSuggested && (
        <Reasons title="Meet is not suggested:">
          {comparison.reasons.map((reason) => REASON_LABEL[reason])}
        </Reasons>
      )}
      {comparison?.meetSuggested && meetReady && (
        <p className="mt-3 text-sm text-slate-300">
          The estimated times are better with Meet. The decision is yours.
        </p>
      )}
      {confirming && meetReady && comparison?.meet && (
        <MeetConfirm
          key={confirmKey}
          detail={detail}
          comparison={comparison}
          meet={comparison.meet}
          busy={busy}
          onBack={() => setConfirming(false)}
          onSend={() => {
            setConfirming(false)
            onInstruct({
              instruction: 'MEET',
              confirmed: true,
              answersConfirmedByVoice: true,
              noticeId,
            })
          }}
        />
      )}
    </Panel>
  )
}

function Reasons({ title, children }: { title: string; children: string[] }) {
  return (
    <div className="mt-3 text-sm">
      <p className="font-semibold">{title}</p>
      <ul className="list-disc pl-5 text-slate-300">
        {children.map((reason) => (
          <li key={reason}>{reason}</li>
        ))}
      </ul>
    </div>
  )
}
