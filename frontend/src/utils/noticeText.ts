import { isMessageKey, type MessageKey } from '../i18n'
import type { NoticeView, PartyRole } from '../types/incident'

interface NoticeText {
  /** What to do now. */
  main: MessageKey
  /** What changed, if that is not clear from the main text. */
  reason: MessageKey | null
}

function mainText(party: PartyRole, notice: NoticeView | null): NoticeText {
  const ambulance = party === 'AMBULANCE'
  const stay: MessageKey = ambulance ? 'notice.stay.ambulance' : 'safety.doNotMove'
  if (!notice) return { main: stay, reason: null }
  if (notice.kind === 'CANCELLED') return { main: 'notice.cancelled', reason: null }
  if (notice.instruction === 'MEET') {
    if (ambulance) return { main: 'notice.meet.ambulance', reason: null }
    if (notice.messageKey === 'notice.meet.other') return { main: 'notice.meet.other', reason: null }
    return { main: party === 'REPORTER' ? 'notice.meet.reporter' : 'notice.meet', reason: null }
  }
  switch (notice.messageKey) {
    case 'notice.stay':
      return { main: stay, reason: null }
    case 'notice.volunteerChanged':
      // This text already holds the instruction for the reporter and volunteer.
      return ambulance
        ? { main: stay, reason: 'notice.changed' }
        : { main: 'notice.volunteerChanged', reason: null }
    default:
      return {
        main: stay,
        reason: isMessageKey(notice.messageKey) ? notice.messageKey : 'notice.changed',
      }
  }
}

/** Chooses the wording for one party (docs/INTERFACES.md section 5). */
export function noticeText(
  party: PartyRole,
  notice: NoticeView | null,
  unreachable: boolean,
): NoticeText {
  const known = mainText(party, notice)
  if (!unreachable || party === 'AMBULANCE' || notice?.instruction === 'MEET') return known
  // Contact lost before a Meet instruction. Keep showing the last known news below it.
  const news = known.main === 'safety.doNotMove' ? known.reason : known.main
  return { main: 'safety.contactLost', reason: news }
}
