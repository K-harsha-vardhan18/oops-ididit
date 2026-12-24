import { useNow } from '../../hooks/useNow'
import type { VolunteerView } from '../../types/incident'
import type { Translate } from '../../utils/language'
import { BigButton } from './BigButton'
import { CheckIcon, CrossIcon } from './icons'

interface OfferScreenProps {
  t: Translate
  view: VolunteerView
  clockOffset: number
  busy: boolean
  onAccept: () => void
  onReject: () => void
}

/** The offer, before the volunteer has answered. The exact place is shown only after accepting. */
export function OfferScreen({ t, view, clockOffset, busy, onAccept, onReject }: OfferScreenProps) {
  const now = useNow(true) + clockOffset
  const secondsLeft = view.expiresAt
    ? Math.max(0, Math.ceil((Date.parse(view.expiresAt) - now) / 1000))
    : null
  const late = secondsLeft === 0

  return (
    <>
      <section className="grid gap-1">
        <h1 className="text-2xl leading-tight font-bold">{t('offer.title')}</h1>
        {view.drivingMinutes !== null && (
          <p className="text-xl font-semibold">
            {t('offer.minutes', { minutes: Math.max(1, Math.round(view.drivingMinutes)) })}
          </p>
        )}
        {secondsLeft !== null && (
          <p role="timer" className="min-h-8 text-xl font-bold tabular-nums">
            {late ? t('offer.expired') : t('offer.timeLeft', { seconds: secondsLeft })}
          </p>
        )}
      </section>
      <div className="grid gap-3">
        <BigButton
          look="primary"
          className="min-h-20 text-2xl"
          disabled={busy || late}
          onClick={onAccept}
        >
          <CheckIcon className="h-8 w-8" /> {t('offer.accept')}
        </BigButton>
        <BigButton className="min-h-16 text-xl" disabled={busy || late} onClick={onReject}>
          <CrossIcon className="h-7 w-7" /> {t('offer.reject')}
        </BigButton>
      </div>
      <Duties t={t} view={view} />
    </>
  )
}

export function Duties({ t, view }: { t: Translate; view: VolunteerView }) {
  return (
    <section className="rounded-xl border-2 border-slate-300 p-3">
      <h2 className="text-lg font-bold">
        {t('offer.yourDuties')} ({t(`tier.${view.tier}`)})
      </h2>
      <p className="mt-1 text-lg leading-snug">{t(`duty.${view.tier}`)}</p>
    </section>
  )
}
