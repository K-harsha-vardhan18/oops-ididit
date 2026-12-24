import type { NoticeView, PartyRole } from '../../types/incident'
import type { Translate } from '../../utils/language'
import { noticeText } from '../../utils/noticeText'
import { CheckIcon, GoIcon, StopIcon, WarningIcon } from './icons'

interface NoticePanelProps {
  t: Translate
  party: PartyRole
  notice: NoticeView | null
  unreachable: boolean
  acknowledging: boolean
  onAcknowledge: (noticeId: number) => void
}

/**
 * The current instruction, always visible. Its lines keep their place, so the buttons below do
 * not move when a poll brings news.
 */
export function NoticePanel({
  t,
  party,
  notice,
  unreachable,
  acknowledging,
  onAcknowledge,
}: NoticePanelProps) {
  const { main, reason } = noticeText(party, notice, unreachable)
  const go = notice?.instruction === 'MEET' || (party === 'AMBULANCE' && notice?.kind !== 'CANCELLED')
  const waiting = notice !== null && !notice.acknowledged
  const look = go
    ? 'border-blue-800 bg-blue-50'
    : unreachable
      ? 'border-red-700 bg-red-50'
      : 'border-amber-600 bg-amber-100'

  return (
    <section className={`rounded-xl border-4 p-3 ${look}`}>
      <div aria-live="assertive" className="flex min-h-14 items-center gap-3">
        {go ? <GoIcon className="h-10 w-10" /> : <StopIcon className="h-10 w-10" />}
        <div>
          <p className="text-xl leading-tight font-bold">{t(main)}</p>
          {reason && <p className="mt-1 text-base font-semibold">{t(reason)}</p>}
        </div>
      </div>
      <div className="mt-2 flex min-h-14 items-center justify-between gap-3">
        <p className="flex items-center gap-2 text-sm font-medium" role="status">
          {unreachable ? (
            <>
              <WarningIcon /> {t('status.offline')}
            </>
          ) : (
            waiting && t('notice.mustAcknowledge')
          )}
        </p>
        {waiting && (
          <button
            type="button"
            disabled={acknowledging}
            onClick={() => onAcknowledge(notice.id)}
            className="min-h-14 min-w-28 shrink-0 rounded-xl bg-slate-950 px-4 text-lg font-bold text-white active:bg-slate-700 disabled:opacity-60"
          >
            {t('action.gotIt')}
          </button>
        )}
        {notice?.acknowledged && (
          <p className="flex shrink-0 items-center gap-2 text-base font-bold">
            <CheckIcon /> {t('action.gotIt')}
          </p>
        )}
      </div>
    </section>
  )
}
