import { useEffect } from 'react'
import { useSpokenText } from '../../hooks/useSpokenText'
import type { Language, NoticeView, PartyRole } from '../../types/incident'
import { loadClip } from '../../utils/audioClips'
import type { Translate } from '../../utils/language'
import { noticeText } from '../../utils/noticeText'
import { AudioButton } from './AudioButton'
import { CheckIcon, GoIcon, StopIcon, WarningIcon } from './icons'

interface NoticePanelProps {
  t: Translate
  /** Give it where the instruction can be listened to. */
  language?: Language
  party: PartyRole
  notice: NoticeView | null
  unreachable: boolean
  acknowledging: boolean
  onAcknowledge: (noticeId: number) => void
}

/**
 * The current instruction. It stays in view while the page scrolls (except on very low screens,
 * where it would cover too much), and shrinks once it is acknowledged.
 */
export function NoticePanel({
  t,
  language,
  party,
  notice,
  unreachable,
  acknowledging,
  onAcknowledge,
}: NoticePanelProps) {
  const { main, reason } = noticeText(party, notice, unreachable)
  // Without contact only the instruction is read out: older news after it could contradict it.
  const spoken = useSpokenText(language, reason && !unreachable ? [main, reason] : [main])
  useEffect(() => {
    // Fetched while there is a connection, because it is needed when there is none.
    if (language) void loadClip(language, 'safety.contactLost')
  }, [language])
  const drivesOrRides = notice?.instruction === 'MEET' && notice.messageKey !== 'notice.meet.other'
  const go = drivesOrRides || (party === 'AMBULANCE' && notice?.kind !== 'CANCELLED')
  const waiting = notice !== null && !notice.acknowledged
  const look = go
    ? 'border-blue-800 bg-blue-50'
    : unreachable
      ? 'border-red-700 bg-red-50'
      : 'border-amber-600 bg-amber-100'

  return (
    <div className="top-20 z-10 -mx-3 -mt-3 bg-white p-3 pb-1 [@media(min-height:560px)]:sticky">
      <section className={`rounded-xl border-4 p-3 ${look}`}>
        <div className="flex min-h-14 items-center gap-3">
          {go ? <GoIcon className="h-10 w-10" /> : <StopIcon className="h-10 w-10" />}
          <div aria-live="assertive" className="grow">
            <p className="text-xl leading-tight font-bold">{t(main)}</p>
            {reason && <p className="mt-1 text-base font-semibold">{t(reason)}</p>}
          </div>
          <AudioButton t={t} spoken={spoken} />
          {notice?.acknowledged && (
            <p className="flex shrink-0 flex-col items-center text-sm font-bold">
              <CheckIcon /> {t('action.gotIt')}
            </p>
          )}
        </div>
        {unreachable && (
          <p role="status" className="mt-2 flex items-center gap-2 text-base font-bold">
            <WarningIcon /> {t('status.offline')}
          </p>
        )}
        {waiting && (
          <div className="mt-2 flex items-center justify-between gap-3">
            <p className="text-sm font-medium">{t('notice.mustAcknowledge')}</p>
            <button
              type="button"
              disabled={acknowledging}
              onClick={() => onAcknowledge(notice.id)}
              className="min-h-14 min-w-28 shrink-0 rounded-xl bg-slate-950 px-4 text-lg font-bold text-white active:bg-slate-700 disabled:opacity-60"
            >
              {t('action.gotIt')}
            </button>
          </div>
        )}
      </section>
    </div>
  )
}
