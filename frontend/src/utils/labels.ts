// Plain English for the codes shown on the dispatcher pages.
import type {
  AckView,
  AnswerValue,
  MeetBlocker,
  NotSuggestedReason,
  OfferView,
  PartyRole,
  QuestionKey,
  Tier,
  VolunteerSearchState,
} from '../types/incident'
import type { AssignmentStatus, RequestStatus } from '../types'

export const QUESTION_LABEL: Record<QuestionKey, string> = {
  REACTS: 'Reacts?',
  BREATHING: 'Breathing?',
  BLEEDING: 'Heavy bleeding?',
  TRAPPED: 'Trapped?',
}

export const ANSWER_LABEL: Record<AnswerValue, string> = {
  YES: 'Yes',
  NO: 'No',
  NOT_SURE: 'Not sure',
}

export const PARTY_LABEL: Record<PartyRole, string> = {
  REPORTER: 'Reporter',
  VOLUNTEER: 'Volunteer',
  AMBULANCE: 'Ambulance',
}

/** Which of the two searches a volunteer was asked for. */
export function searchLabel(offer: OfferView): string {
  if (offer.forNearest && offer.forDriver) return 'Nearest and driver'
  return offer.forDriver ? 'Driver' : 'Nearest'
}

/** Two volunteers can be on one incident, so they are named, with the reason they were asked. */
export function ackLabel(ack: AckView, offers: OfferView[]): string {
  const offer = offers.find((o) => o.id === ack.offerId)
  return offer ? `${searchLabel(offer)}: ${offer.volunteerName}` : PARTY_LABEL[ack.party]
}

export const TIER_LABEL: Record<Tier, string> = {
  HELPER: 'Helper',
  FIRST_AIDER: 'First aider',
  TRANSPORTER: 'Transporter',
}

export const SEARCH_LABEL: Record<VolunteerSearchState, string> = {
  WAITING_FOR_LOCATION: 'Waiting for a location',
  SEARCHING: 'Asking volunteers',
  NONE_FOUND: 'Nobody has accepted',
  ON_THE_WAY: 'On the way',
  ARRIVED: 'Arrived',
}

export const INCIDENT_LABEL: Record<RequestStatus, string> = {
  CREATED: 'Open',
  UNASSIGNED: 'Open, no volunteer',
  ASSIGNED: 'Volunteer assigned',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export const OFFER_LABEL: Record<AssignmentStatus, string> = {
  ASSIGNED: 'Waiting for an answer',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected',
  EXPIRED: 'Expired',
  CANCELLED: 'Cancelled',
  COMPLETED: 'Completed',
}

export const BLOCKER_LABEL: Record<MeetBlocker, string> = {
  INCIDENT_CLOSED: 'The incident is closed.',
  NO_VOLUNTEER: 'No volunteer has accepted.',
  NOT_VERIFIED: 'The driver is not verified any more.',
  NOT_TRANSPORTER: 'Nobody who accepted is a transporter.',
  VOLUNTEER_NOT_ARRIVED: 'The driver has not arrived yet.',
  TRAPPED: 'The victim is trapped, or may be.',
  TRAPPED_NOT_ANSWERED: 'The driver has not checked, after arriving, whether the victim is trapped.',
  NO_MEETING_POINT: 'No meeting point was found.',
}

export const REASON_LABEL: Record<NotSuggestedReason, string> = {
  NO_VOLUNTEER: 'There is no volunteer.',
  NOT_TRANSPORTER: 'The volunteer is not a transporter.',
  NO_ROUTE: 'No route was found.',
  VOLUNTEER_NOT_BEFORE_AMBULANCE: 'The volunteer does not get there before the ambulance.',
  GAIN_TOO_SMALL: 'It brings paramedic care forward by too little.',
  HOSPITAL_LATER: 'The victim would reach hospital later.',
}

export const NOTICE_LABEL: Record<string, string> = {
  'notice.stay': 'Stay',
  'notice.meet': 'Meet',
  'notice.locationChanged': 'Location changed (back to Stay)',
  'notice.volunteerChanged': 'Volunteer cancelled (back to Stay)',
  'notice.cancelled': 'Incident cancelled',
}

export const formatTime = (iso: string) =>
  new Date(iso).toLocaleTimeString('en-IN', { hour12: false })

export const formatPlace = (place: { latitude: number; longitude: number }) =>
  `${place.latitude.toFixed(4)}, ${place.longitude.toFixed(4)}`
