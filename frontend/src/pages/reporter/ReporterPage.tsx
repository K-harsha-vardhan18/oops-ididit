import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { reporterApi } from '../../api/links'
import { AnswerList } from '../../components/phone/AnswerList'
import { BigButton } from '../../components/phone/BigButton'
import { HelpOffer } from '../../components/phone/HelpOffer'
import { CheckIcon, PinIcon } from '../../components/phone/icons'
import { LocationStep } from '../../components/phone/LocationStep'
import { NoticePanel } from '../../components/phone/NoticePanel'
import { ActionError, PageStatus } from '../../components/phone/PageStatus'
import { PhonePage } from '../../components/phone/PhonePage'
import { QuestionScreen } from '../../components/phone/QuestionScreen'
import { SmsFallback } from '../../components/phone/SmsFallback'
import { useAnswerSender } from '../../hooks/useAnswerSender'
import { useKeepLink } from '../../hooks/useKeepLink'
import { useLinkView } from '../../hooks/useLinkView'
import { useReporterLanguage } from '../../hooks/useReporterLanguage'
import type { MessageKey } from '../../i18n'
import {
  QUESTIONS,
  type GeoPoint,
  type QuestionKey,
  type VolunteerSearchState,
} from '../../types/incident'
import { newestAnswer } from '../../utils/answers'
import { errorText } from '../../utils/errorText'
import { translator } from '../../utils/language'
import { smsMessage } from '../../utils/smsMessage'

const VOLUNTEER_TEXT: Record<VolunteerSearchState, MessageKey> = {
  WAITING_FOR_LOCATION: 'reporter.volunteer.waitingForLocation',
  SEARCHING: 'reporter.volunteer.searching',
  NONE_FOUND: 'reporter.volunteer.noneFound',
  ON_THE_WAY: 'reporter.volunteer.onTheWay',
  ARRIVED: 'reporter.volunteer.arrived',
}

type Step = 'LOCATION' | QuestionKey | 'DONE'

export function ReporterPage() {
  const { token = '' } = useParams()
  const link = useLinkView('reporter', token, reporterApi.get)
  const { view, action, send } = link
  const answers = useAnswerSender({
    send: (answer) => send(() => reporterApi.answer(token, answer)),
    clockOffset: link.clockOffset,
    connectedAt: link.dataUpdatedAt,
    unsent: link.unsent,
  })
  const closed = view?.status === 'COMPLETED' || view?.status === 'CANCELLED'
  useKeepLink({ token, link, pending: answers.pending, closed })

  const [language, changeLanguage] = useReporterLanguage(
    view?.language,
    link.dataUpdatedAt,
    (next) => send(() => reporterApi.setLanguage(token, next)),
  )
  const t = translator(language)

  const [chosenStep, setChosenStep] = useState<Step | null>(null)
  const [locationSkipped, setLocationSkipped] = useState(false)
  /** Chosen here, but not (yet) known to the server. */
  const [unsentLocation, setUnsentLocation] = useState<GeoPoint | null>(null)

  /** Shows a step, or the next open one, from the top of the page. */
  function goTo(step: Step | null) {
    setChosenStep(step)
    window.scrollTo({ top: 0 })
  }

  if (!view) {
    return (
      <PhonePage t={t} language={language} onLanguage={changeLanguage}>
        <PageStatus
          t={t}
          notFound={link.notFound}
          unreachable={link.unreachable}
          withVictim={!link.wasMeet}
        />
      </PhonePage>
    )
  }

  const valueOf = (question: QuestionKey) =>
    answers.pending[question]?.value ??
    newestAnswer(view.answers, question, 'REPORTER')?.value ??
    null
  const nextStep: Step =
    !view.location && !locationSkipped
      ? 'LOCATION'
      : (QUESTIONS.find((question) => !valueOf(question)) ?? 'DONE')
  const step = chosenStep ?? nextStep
  const nobodyYet = view.volunteer !== 'ON_THE_WAY' && view.volunteer !== 'ARRIVED'

  return (
    <PhonePage t={t} language={language} onLanguage={changeLanguage}>
      {/* A completed incident has no instruction any more. */}
      {view.status !== 'COMPLETED' && (
        <NoticePanel
          t={t}
          language={language}
          party="REPORTER"
          notice={view.notice}
          unreachable={link.unreachable}
          acknowledging={action.isPending}
          onAcknowledge={(id) => action.mutate(() => reporterApi.acknowledge(token, id))}
        />
      )}
      <p role="status" className="flex min-h-14 items-center text-lg leading-snug font-semibold">
        {t(closed ? 'incident.closed' : VOLUNTEER_TEXT[view.volunteer])}
      </p>
      {action.isError && <ActionError>{t(errorText(action.error))}</ActionError>}

      {!closed && (
        <>
          {step === 'LOCATION' && (
            <LocationStep
              t={t}
              saved={unsentLocation ?? view.location}
              sending={action.isPending}
              onLocation={(location) => {
                setUnsentLocation(location)
                action.mutate(() => reporterApi.setLocation(token, location), {
                  onSuccess: () => {
                    setUnsentLocation(null)
                    goTo(null)
                  },
                })
              }}
              onSkip={() => {
                setLocationSkipped(true)
                goTo(null)
              }}
            />
          )}
          {step === 'DONE' && (
            <h1 className="flex items-center gap-3 text-2xl font-bold">
              <CheckIcon className="h-8 w-8" /> {t('question.allSent')}
            </h1>
          )}
          {step !== 'LOCATION' && step !== 'DONE' && (
            <QuestionScreen
              t={t}
              language={language}
              question={step}
              selected={valueOf(step)}
              layoutKey={view.notice?.id ?? 0}
              onAnswer={(question, value) => {
                answers.answer(question, value)
                goTo(null)
              }}
            />
          )}

          <SmsFallback
            t={t}
            pending={answers.pending}
            message={smsMessage(token, unsentLocation ?? view.location, valueOf)}
          />
          <AnswerList
            t={t}
            source="REPORTER"
            answers={view.answers}
            pending={answers.pending}
            onChange={goTo}
            onRetry={answers.retry}
          />
          {step !== 'LOCATION' && (
            <BigButton
              look={view.location ? 'outline' : 'primary'}
              onClick={() => goTo('LOCATION')}
            >
              <PinIcon />
              <span>
                {t(view.location ? 'location.change' : 'location.title')}
                {view.location && (
                  <span className="block text-base font-semibold">{t('location.saved')}</span>
                )}
              </span>
            </BigButton>
          )}
          {nobodyYet && (
            <HelpOffer t={t} onOffer={(phone) => reporterApi.offerHelp(token, phone)} />
          )}
        </>
      )}
    </PhonePage>
  )
}
