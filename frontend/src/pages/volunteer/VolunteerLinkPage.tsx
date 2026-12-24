import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { getErrorCode } from '../../api/client'
import { volunteerLinkApi } from '../../api/links'
import { HelpingScreen } from '../../components/phone/HelpingScreen'
import { NoticePanel } from '../../components/phone/NoticePanel'
import { OfferScreen } from '../../components/phone/OfferScreen'
import { ActionError, PageStatus } from '../../components/phone/PageStatus'
import { PhonePage } from '../../components/phone/PhonePage'
import { useAnswerSender } from '../../hooks/useAnswerSender'
import { useKeepLink } from '../../hooks/useKeepLink'
import { useLinkView } from '../../hooks/useLinkView'
import type { MessageKey } from '../../i18n'
import type { AssignmentStatus } from '../../types'
import { errorText } from '../../utils/errorText'
import { translator, useDeviceLanguage } from '../../utils/language'

const CLOSED_TEXT: Partial<Record<AssignmentStatus, MessageKey>> = {
  EXPIRED: 'offer.expired',
  REJECTED: 'offer.rejected',
  CANCELLED: 'offer.cancelled',
  COMPLETED: 'offer.completed',
}

export function VolunteerLinkPage() {
  const { token = '' } = useParams()
  const link = useLinkView('volunteer', token, volunteerLinkApi.get)
  const { view, action, send } = link
  const answers = useAnswerSender({
    send: (answer) => send(() => volunteerLinkApi.answer(token, answer)),
    clockOffset: link.clockOffset,
    connectedAt: link.dataUpdatedAt,
    unsent: link.unsent,
  })
  useKeepLink({
    token,
    link,
    pending: answers.pending,
    closed: view !== undefined && view.status in CLOSED_TEXT,
  })
  // The offer's own status does not say that someone else was faster; only the failed accept does.
  const [taken, setTaken] = useState(false)
  const [deviceLanguage] = useDeviceLanguage()
  const language = view?.language ?? deviceLanguage
  const t = translator(language)

  // What matters now is always at the top. Without this, someone who had scrolled down would not see it.
  const stage = `${view?.status} ${view?.arrivedAt} ${view?.notice?.id}`
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [stage])

  if (!view) {
    return (
      <PhonePage t={t} language={language}>
        <PageStatus
          t={t}
          notFound={link.notFound}
          unreachable={link.unreachable}
          withVictim={!link.wasMeet}
        />
      </PhonePage>
    )
  }

  const closedText = taken ? 'offer.taken' : CLOSED_TEXT[view.status]
  const act = (name: Parameters<typeof volunteerLinkApi.act>[1]) =>
    action.mutate(() => volunteerLinkApi.act(token, name), {
      onError: (error) => setTaken(getErrorCode(error) === 'OFFER_TAKEN'),
    })

  const notice = (
    <>
      <NoticePanel
        t={t}
        language={language}
        party="VOLUNTEER"
        notice={view.notice}
        unreachable={link.unreachable}
        acknowledging={action.isPending}
        onAcknowledge={(id) => action.mutate(() => volunteerLinkApi.acknowledge(token, id))}
      />
      {action.isError && <ActionError>{t(errorText(action.error))}</ActionError>}
    </>
  )

  if (closedText) {
    return (
      <PhonePage t={t} language={language}>
        {/* Only there if the incident was cancelled while this volunteer was helping. */}
        {view.notice ? (
          notice
        ) : (
          <p role="status" className="rounded-xl border-4 border-slate-700 p-5 text-2xl font-bold">
            {t(closedText)}
          </p>
        )}
      </PhonePage>
    )
  }

  return (
    <PhonePage t={t} language={language}>
      {notice}
      {view.status === 'ASSIGNED' ? (
        <OfferScreen
          t={t}
          view={view}
          clockOffset={link.clockOffset}
          busy={action.isPending}
          onAccept={() => act('accept')}
          onReject={() => act('reject')}
        />
      ) : (
        <HelpingScreen
          t={t}
          token={token}
          view={view}
          answers={answers}
          busy={action.isPending}
          onAction={act}
          onCancel={() => action.mutate(() => volunteerLinkApi.cancel(token))}
        />
      )}
    </PhonePage>
  )
}
