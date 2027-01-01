import { useRef, useState } from 'react'
import type { VolunteerAction } from '../../api/links'
import type { useAnswerSender } from '../../hooks/useAnswerSender'
import {
  QUESTIONS,
  type QuestionKey,
  type VolunteerView,
} from '../../types/incident'
import { newestAnswer } from '../../utils/answers'
import type { Translate } from '../../utils/language'
import { smsMessage } from '../../utils/smsMessage'
import { BaseMap } from '../map/BaseMap'
import { AnswerList } from './AnswerList'
import { BigButton } from './BigButton'
import { ConfirmButton } from './ConfirmButton'
import { CheckIcon, WarningIcon } from './icons'
import { Duties } from './OfferScreen'
import { QuestionScreen } from './QuestionScreen'
import { SmsFallback } from './SmsFallback'

interface HelpingScreenProps {
  t: Translate
  token: string
  view: VolunteerView
  answers: ReturnType<typeof useAnswerSender>
  busy: boolean
  onAction: (action: VolunteerAction) => void
  onCancel: () => void
}

/** After accepting: go there, arrive, check the answers, follow the dispatcher's instruction. */
export function HelpingScreen({ t, token, view, answers, busy, onAction, onCancel }: HelpingScreenProps) {
  const arrived = view.arrivedAt !== null
  // The meeting point appears only after the dispatcher has sent Meet.
  const meetingPoint = view.notice?.instruction === 'MEET' ? view.notice.meetingPoint : null
  // The victim is with the other volunteer, so this one cannot hand them over.
  const otherIsDriving = view.notice?.messageKey === 'notice.meet.other'
  // The map comes first when there is somewhere to go.
  const goSomewhere = meetingPoint !== null || view.notice?.messageKey === 'notice.locationChanged'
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
          {goSomewhere && map}
          <BigButton look="dark" disabled={busy} onClick={() => onAction('worse')}>
            <WarningIcon /> {t('volunteer.worse')}
          </BigButton>
          {view.victimWorseReported && (
            <p role="status" className="flex items-center gap-2 text-lg font-semibold">
              <CheckIcon />
              {t(view.victimWorseSeen ? 'status.dispatcherReceived' : 'volunteer.worseSent')}
            </p>
          )}
          <CheckAnswers t={t} token={token} view={view} answers={answers} />
          {!goSomewhere && map}
        </>
      )}
      {/* The duties of a transporter mention driving to the meeting point. */}
      {!otherIsDriving && <Duties t={t} view={view} />}
      {arrived && !otherIsDriving && (
        <ConfirmButton
          t={t}
          label="volunteer.complete"
          question="volunteer.completeConfirm"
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
    <>
      {meetingPoint && (
        <h2 className="text-xl font-bold">
          {t('ambulance.meetingPoint')}
          <span className="block text-base font-semibold">{meetingPoint.label}</span>
        </h2>
      )}
      <BaseMap
        label={t(meetingPoint ? 'ambulance.meetingPoint' : 'ambulance.accident')}
        places={places}
        routes={meetingPoint ? [{ points: view.routeToMeetingPoint, color: '#1e40af' }] : []}
        className="h-72 rounded-xl border-2 border-slate-700"
      />
    </>
  )
}

/** The four questions again, marked with what was said before until this volunteer answers. */
function CheckAnswers({
  t,
  token,
  view,
  answers,
}: Pick<HelpingScreenProps, 't' | 'token' | 'view' | 'answers'>) {
  const [chosen, setChosen] = useState<QuestionKey | null>(null)
  const section = useRef<HTMLElement>(null)
  // The other volunteer may have answered too. What this one said before arriving must be checked again.
  const arrivedAt = Date.parse(view.arrivedAt ?? '')
  const ownAnswers = view.ownAnswers.filter((a) => Date.parse(a.receivedAt) >= arrivedAt)
  const ownValue = (question: QuestionKey) =>
    answers.pending[question]?.value ?? newestAnswer(ownAnswers, question, 'VOLUNTEER')?.value
  const earlierValue = (question: QuestionKey) =>
    newestAnswer(view.answers, question, 'VOLUNTEER')?.value ??
    newestAnswer(view.answers, question, 'REPORTER')?.value
  const question = chosen ?? QUESTIONS.find((q) => !ownValue(q))

  return (
    <section ref={section} className="grid scroll-mt-64 gap-3">
      <h2 className="flex items-center gap-2 text-xl font-bold">
        {!question && <CheckIcon />}
        {t(question ? 'volunteer.checkAnswers' : 'question.allSent')}
      </h2>
      {question && !ownValue(question) && earlierValue(question) && (
        <p className="text-lg">{t('volunteer.saidBefore')}</p>
      )}
      {question && (
        <QuestionScreen
          t={t}
          language={view.language}
          question={question}
          selected={ownValue(question) ?? earlierValue(question) ?? null}
          layoutKey={view.notice?.id ?? 0}
          onAnswer={(q, value) => {
            answers.answer(q, value)
            setChosen(null)
          }}
        />
      )}
      <SmsFallback
        t={t}
        pending={answers.pending}
        message={smsMessage(token, view.incidentLocation, ownValue)}
      />
      <AnswerList
        t={t}
        source="VOLUNTEER"
        answers={ownAnswers}
        pending={answers.pending}
        onChange={(q) => {
          setChosen(q)
          section.current?.scrollIntoView()
        }}
        onRetry={answers.retry}
      />
    </section>
  )
}
