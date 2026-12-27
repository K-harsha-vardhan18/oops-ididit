import { useState } from 'react'
import type { CareOption, IncidentDetail, RendezvousResult } from '../../types/incident'
import { ANSWER_LABEL, QUESTION_LABEL } from '../../utils/labels'
import { Button } from '../ui'

interface MeetConfirmProps {
  detail: IncidentDetail
  comparison: RendezvousResult
  meet: CareOption
  busy: boolean
  onBack: () => void
  onSend: () => void
}

/** Second step before Meet: both boxes start empty and both are needed. */
export function MeetConfirm({
  detail,
  comparison,
  meet,
  busy,
  onBack,
  onSend,
}: MeetConfirmProps) {
  const [voice, setVoice] = useState(false)
  const [sure, setSure] = useState(false)
  const wait = comparison.waitOption
  const notDriving = [detail.nearest, detail.driver].find(
    (offer) => offer?.status === 'ACCEPTED' && offer.id !== detail.meetDriver?.id,
  )

  return (
    <div
      role="group"
      aria-label="Confirm Meet"
      className="mt-4 space-y-3 rounded-md border-2 border-amber-400 p-4 text-sm"
    >
      <p className="text-base font-semibold">
        Confirm Meet: {detail.meetDriver?.volunteerName} drives the victim to{' '}
        {meet.meetingPoint?.label}
      </p>
      {notDriving && <p>{notDriving.volunteerName} is told that they are not driving.</p>}
      <p>
        Paramedic after about {Math.round(meet.paramedicContactMinutes)} minutes
        {wait && ` instead of ${Math.round(wait.paramedicContactMinutes)}`}.
        {!comparison.meetSuggested && ' Meet is not suggested, see the reasons above.'}
      </p>
      <ul className="flex flex-wrap gap-x-5 gap-y-1">
        {detail.currentAnswers.map((answer) => (
          <li key={answer.id}>
            {QUESTION_LABEL[answer.question]} <strong>{ANSWER_LABEL[answer.value]}</strong>
          </li>
        ))}
      </ul>
      <Check checked={voice} onChange={setVoice}>
        I have confirmed these answers by voice on the phone.
      </Check>
      <Check checked={sure} onChange={setSure}>
        I decide that this volunteer moves the victim to the meeting point.
      </Check>
      <div className="flex gap-3 pt-1">
        <Button look="primary" disabled={busy || !voice || !sure} onClick={onSend}>
          Send Meet
        </Button>
        <Button onClick={onBack}>Back</Button>
      </div>
    </div>
  )
}

interface CheckProps {
  checked: boolean
  onChange: (checked: boolean) => void
  children: string
}

function Check({ checked, onChange, children }: CheckProps) {
  return (
    <label className="flex cursor-pointer items-center gap-3">
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-5 w-5"
      />
      {children}
    </label>
  )
}
