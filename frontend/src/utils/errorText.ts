import { getErrorCode, isUnreachable } from '../api/client'
import type { MessageKey } from '../i18n'

const BY_CODE: Record<string, MessageKey> = {
  LINK_NOT_FOUND: 'error.linkNotFound',
  OFFER_EXPIRED: 'offer.expired',
  OFFER_TAKEN: 'offer.taken',
  OFFER_CLOSED: 'offer.cancelled',
  NOT_THE_DRIVER: 'notice.meet.other',
  INCIDENT_CLOSED: 'incident.closed',
  NOTICE_OUTDATED: 'notice.changed',
}

/** Text for a failed action on a reporter, volunteer or ambulance page. */
export function errorText(error: unknown): MessageKey {
  if (isUnreachable(error)) return 'status.notSent'
  return BY_CODE[getErrorCode(error) ?? ''] ?? 'error.generic'
}
