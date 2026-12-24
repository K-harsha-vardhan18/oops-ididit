import { useState } from 'react'
import type { VolunteerAction } from '../../api/links'
import type { useAnswerSender } from '../../hooks/useAnswerSender'
import { QUESTIONS, type QuestionKey, type VolunteerView } from '../../types/incident'
import { newestAnswer } from '../../utils/answers'
import type { Translate } from '../../utils/language'
import { BaseMap } from '../map/BaseMap'
import { AnswerList } from './AnswerList'
import { BigButton } from './BigButton'
import { ConfirmButton } from './ConfirmButton'
import { CheckIcon, WarningIcon } from './icons'
import { Duties } from './OfferScreen'
import { QuestionScreen } from './QuestionScreen'

interface HelpingScreenProps {
  t: Translate
  view: VolunteerView
  answers: ReturnType<typeof useAnswerSender>
  busy: boolean
  onAction: (action: VolunteerAction) => void
  onCancel: () => void
}

/** After accepting: go there, arrive, check the answers, follow the dispatcher's instruction. */
export function HelpingScreen({ t, view, answers, busy, onAction, onCancel }: HelpingScreenProps) {
  const arrived = view.arrivedAt !== null
  // The meeting point appears only after the dispatcher has sent Meet.
  const meetingPoint = view.notice?.instruction === 'MEET' ? view.notice.meetingPoint : null
  const map = <VolunteerMap t={t} view={view} meetingPoint={meetingPoint} />

  return (
    <>
      {!arrived && (
        <>
          <h1 className="text-2xl font-bold">{t('volunteer.goToCrash')}</h1>
          {map}
          <BigButton
            look="primary"
            size="large"
            disabled={busy}
            onClick={() => onAction('arrived')}
          >
            {t('volunteer.arrived')}
          </BigButton>
        </>
      )}
      {arrived && (
        <>
          {meetingPoint && map}
          <BigButton look="dark" disabled={busy} onClick={() => onAction('worse')}>
            <WarningIcon /> {t('volunteer.worse')}
          </BigButton>
          {view.victimWorseReported && (
            <p role="status" className="flex items-center gap-2 text-lg font-semibold">
              <CheckIcon />
              {t(view.victimWorseSeen ? 'status.dispatcherReceived' : 'volunteer.worseSent')}
            </p>
          )}
          <CheckAnswers t={t} view={view} answers={answers} />
          {!meetingPoint && map}
        </>
      )}
      <Duties t={t} view={view} />
      {arrived && (
        <ConfirmButton
          t={t}
          label="volunteer.complete"
          question="volunteer.complete"
          disabled={busy}
          onConfirm={() => onAction('complete')}
        />
      )}
      <ConfirmButton
        t={t}
        label="volunteer.cancel"
        question="volunteer.cancelConfirm"
        disabled={busy}
        onConfirm={onCancel}
      />
    </>
  )
}

interface VolunteerMapProps {
  t: Translate
  view: VolunteerView
  meetingPoint: NonNullable<VolunteerView['notice']>['meetingPoint']
}

function VolunteerMap({ t, view, meetingPoint }: VolunteerMapProps) {
  if (!view.incidentLocation) return null
  const places = [{ location: view.incidentLocation, label: t('ambulance.accident') }]
  if (meetingPoint) {
    places.push({ location: meetingPoint.location, label: t('ambulance.meetingPoint') })
  }
  return (
    <BaseMap
      label={t(meetingPoint ? 'ambulance.meetingPoint' : 'ambulance.accident')}
      places={places}
      routes={meetingPoint ? [{ points: view.routeToMeetingPoint, color: '#1e40af' }] : []}
      className="h-72 rounded-xl border-2 border-slate-700"
    />
  )
}

/** The four questions again, marked with what the reporter said until the volunteer answers. */
function CheckAnswers({ t, view, answers }: Pick<HelpingScreenProps, 't' | 'view' | 'answers'>) {
  const [chosen, setChosen] = useState<QuestionKey | null>(null)
  const ownValue = (question: QuestionKey) =>
    answers.pending[question]?.value ?? newestAnswer(view.answers, question, 'VOLUNTEER')?.value
  const question = chosen ?? QUESTIONS.find((q) => !ownValue(q))

  return (
    <section className="grid gap-3">
      <h2 className="flex items-center gap-2 text-xl font-bold">
        {!question && <CheckIcon />}
        {t(question ? 'volunteer.checkAnswers' : 'question.allSent')}
      </h2>
      {question && (
        <QuestionScreen
          t={t}
          question={question}
          selected={
            ownValue(question) ?? newestAnswer(view.answers, question, 'REPORTER')?.value ?? null
          }
          layoutKey={view.notice?.id ?? 0}
          onAnswer={(q, value) => {
            answers.answer(q, value)
            setChosen(null)
          }}
        />
      )}
      <AnswerList
        t={t}
        source="VOLUNTEER"
        answers={view.answers}
        pending={answers.pending}
        onChange={setChosen}
        onRetry={answers.retry}
      />
    </section>
  )
}
