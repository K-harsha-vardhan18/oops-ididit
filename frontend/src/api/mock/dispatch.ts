// MOCK dispatch rules, following docs/INTERFACES.md sections 3 to 5.
import type {
  AnswerSource,
  AnswerValue,
  GeoPoint,
  IncidentSource,
  InstructionType,
  Language,
  MeetBlocker,
  MeetingPoint,
  NoticeKind,
  OptionsView,
  PartyRole,
  QuestionKey,
  RaiseIncidentRequest,
  RendezvousResult,
} from '../../types/incident'
import type { AssignmentStatus, Volunteer } from '../../types'
import { incidentClosed, MockError, offerClosed } from './errors'
import { MOCK_MAP } from './map'
import { ambulanceArrival, compare, nearestBase, volunteerArrival } from './routing'
import { newToken, type MockIncident, type MockNotice, type MockOffer, type MockState } from './state'

const OFFER_TIMEOUT_MS = 30_000
const ACK_TIMEOUT_MS = 30_000

export const isClosed = (incident: MockIncident) =>
  incident.status === 'COMPLETED' || incident.status === 'CANCELLED'

export const offersOf = (state: MockState, incident: MockIncident) =>
  state.offers.filter((o) => o.incidentId === incident.id)

export const acceptedOffer = (state: MockState, incident: MockIncident) =>
  offersOf(state, incident).find((o) => o.status === 'ACCEPTED')

export const activeOffer = (state: MockState, incident: MockIncident) =>
  acceptedOffer(state, incident) ??
  offersOf(state, incident).find((o) => o.status === 'ASSIGNED')

export const volunteerOf = (state: MockState, offer: MockOffer) =>
  state.volunteers.find((v) => v.id === offer.volunteerId)!

export const baseOf = (incident: MockIncident) =>
  MOCK_MAP.ambulanceBases.find((b) => b.id === incident.baseId) ?? null

export function positionOf(volunteer: Volunteer): GeoPoint | null {
  return volunteer.latitude === null || volunteer.longitude === null
    ? null
    : { latitude: volunteer.latitude, longitude: volunteer.longitude }
}

function assertOpen(incident: MockIncident) {
  if (isClosed(incident)) throw incidentClosed()
}

function assertAccepted(offer: MockOffer) {
  if (offer.status !== 'ACCEPTED') throw offerClosed()
}

// ---- Time ----

/** The job that closes late offers. The mock runs it at every request. */
export function expireLateOffers(state: MockState) {
  for (const offer of state.offers) {
    if (offer.status !== 'ASSIGNED' || offer.expiresAt > Date.now()) continue
    offer.status = 'EXPIRED'
    search(state, state.incidents.find((i) => i.id === offer.incidentId)!)
  }
}

// ---- Search ----

function search(state: MockState, incident: MockIncident, retry = false) {
  if (!incident.location || isClosed(incident) || activeOffer(state, incident)) return
  const crash = incident.location
  const ambulance = ambulanceArrival(baseOf(incident)!, crash)
  const asked = new Set(
    offersOf(state, incident)
      .filter((o) => !(retry && o.status === 'EXPIRED'))
      .map((o) => o.volunteerId),
  )
  const candidates = state.volunteers
    .filter((v) => isFree(state, v) && positionOf(v) && !asked.has(v.id))
    .map((volunteer) => {
      const arrival = volunteerArrival(positionOf(volunteer)!, crash)
      return {
        volunteer,
        arrival,
        first: volunteer.tier === 'TRANSPORTER' && arrival < ambulance ? 0 : 1,
      }
    })
    .toSorted((a, b) => a.first - b.first || a.arrival - b.arrival)
  if (candidates.length) {
    offerTo(state, incident, candidates[0].volunteer, false)
  } else {
    incident.status = 'UNASSIGNED'
  }
}

function isFree(state: MockState, volunteer: Volunteer) {
  return (
    volunteer.verified &&
    volunteer.status === 'AVAILABLE' &&
    !state.offers.some(
      (o) =>
        o.volunteerId === volunteer.id &&
        (o.status === 'ASSIGNED' || o.status === 'ACCEPTED'),
    )
  )
}

function offerTo(
  state: MockState,
  incident: MockIncident,
  volunteer: Volunteer,
  selfRequested: boolean,
) {
  const offer: MockOffer = {
    id: state.nextId++,
    incidentId: incident.id,
    volunteerId: volunteer.id,
    token: newToken(),
    status: 'ASSIGNED',
    offeredAt: Date.now(),
    expiresAt: Date.now() + OFFER_TIMEOUT_MS,
    acceptedAt: null,
    arrivedAt: null,
    selfRequested,
  }
  state.offers.push(offer)
  incident.status = 'CREATED'
  sendSms(state, incident, 'VOLUNTEER', volunteer.phoneNumber, `/v/${offer.token}`)
}

export function retryUnassigned(state: MockState) {
  state.incidents
    .filter((i) => i.status === 'UNASSIGNED')
    .toSorted((a, b) => a.createdAt - b.createdAt)
    .forEach((incident) => search(state, incident, true))
}

function sendSms(
  state: MockState,
  incident: MockIncident,
  party: PartyRole,
  phoneNumber: string,
  linkPath: string,
) {
  state.sms.push({
    id: state.nextId++,
    incidentId: incident.id,
    direction: 'OUTBOUND',
    party,
    phoneNumber,
    body: `MOCK message. Open: ${window.location.origin}${linkPath}`,
    linkPath,
    createdAt: new Date().toISOString(),
  })
}

// ---- Incident ----

export function raiseIncident(
  state: MockState,
  request: RaiseIncidentRequest,
  source: IncidentSource,
): MockIncident {
  const incident: MockIncident = {
    id: state.nextId++,
    status: 'CREATED',
    source,
    createdAt: Date.now(),
    location: null,
    reporterToken: newToken(),
    ambulanceToken: newToken(),
    reporterPhone: request.reporterPhone ?? null,
    reporterLanguage: request.language ?? 'EN',
    baseId: null,
    victimWorseAt: null,
    victimWorseSeenAt: null,
    cancelReason: null,
  }
  state.incidents.push(incident)
  addNotice(state, incident, 'INSTRUCTION', 'STAY', 'notice.stay')
  if (source === 'DISPATCHER' && incident.reporterPhone) {
    sendSms(state, incident, 'REPORTER', incident.reporterPhone, `/r/${incident.reporterToken}`)
  }
  if (request.location) setLocation(state, incident, request.location)
  return incident
}

export function setLocation(state: MockState, incident: MockIncident, location: GeoPoint) {
  assertOpen(incident)
  const changed = incident.location !== null
  incident.location = { latitude: location.latitude, longitude: location.longitude }
  incident.baseId = nearestBase(incident.location).id
  if (changed) addNotice(state, incident, 'INCIDENT_CHANGED', 'STAY', 'notice.locationChanged')
  search(state, incident)
}

export function setLanguage(incident: MockIncident, language: Language) {
  incident.reporterLanguage = language
}

export function closeIncident(
  state: MockState,
  incident: MockIncident,
  status: 'COMPLETED' | 'CANCELLED',
  reason: string | null = null,
) {
  assertOpen(incident)
  if (status === 'CANCELLED') {
    addNotice(state, incident, 'CANCELLED', 'STAY', 'notice.cancelled')
    incident.cancelReason = reason
  }
  incident.status = status
  for (const offer of offersOf(state, incident)) {
    if (offer.status === 'ACCEPTED') closeOffer(state, offer, status)
    if (offer.status === 'ASSIGNED') offer.status = 'CANCELLED'
  }
  retryUnassigned(state)
}

function closeOffer(state: MockState, offer: MockOffer, status: AssignmentStatus) {
  offer.status = status
  volunteerOf(state, offer).status = 'AVAILABLE'
}

// ---- Answers ----

export function isWorse(question: QuestionKey, value: AnswerValue): boolean {
  if (value === 'NOT_SURE') return true
  return question === 'REACTS' || question === 'BREATHING' ? value === 'NO' : value === 'YES'
}

export function addAnswer(
  state: MockState,
  incident: MockIncident,
  source: AnswerSource,
  body: { question: QuestionKey; value: AnswerValue; answeredAt?: string },
) {
  assertOpen(incident)
  state.answers.push({
    id: state.nextId++,
    incidentId: incident.id,
    question: body.question,
    value: body.value,
    source,
    answeredAt: body.answeredAt ?? null,
    receivedAt: Date.now(),
    seen: false,
  })
}

/** The volunteer's newest answer, or else the reporter's newest. */
export function currentAnswer(state: MockState, incident: MockIncident, question: QuestionKey) {
  const answers = state.answers.filter(
    (a) => a.incidentId === incident.id && a.question === question,
  )
  return answers.findLast((a) => a.source === 'VOLUNTEER') ?? answers.at(-1)
}

// ---- Notices ----

function addNotice(
  state: MockState,
  incident: MockIncident,
  kind: NoticeKind,
  instruction: InstructionType,
  messageKey: string,
  meetingPoint: MeetingPoint | null = null,
) {
  state.notices.push({
    id: state.nextId++,
    incidentId: incident.id,
    kind,
    instruction,
    messageKey,
    meetingPoint,
    createdAt: Date.now(),
    acks: {},
  })
}

export const noticesOf = (state: MockState, incident: MockIncident) =>
  state.notices.filter((n) => n.incidentId === incident.id)

export const currentNotice = (state: MockState, incident: MockIncident) =>
  noticesOf(state, incident).at(-1)!

export function acknowledge(
  state: MockState,
  incident: MockIncident,
  party: PartyRole,
  noticeId: number,
) {
  const notice = currentNotice(state, incident)
  if (notice.id !== noticeId) {
    throw new MockError(409, 'NOTICE_OUTDATED', 'There is a newer notice')
  }
  notice.acks[party] ??= Date.now()
}

export function isOverdue(
  state: MockState,
  incident: MockIncident,
  notice: MockNotice,
  party: PartyRole,
): boolean {
  if (notice.acks[party] || notice !== currentNotice(state, incident)) return false
  const isFirst = notice === noticesOf(state, incident)[0]
  if (isFirst && party !== 'VOLUNTEER') return false
  const accepted = acceptedOffer(state, incident)?.acceptedAt ?? 0
  const since = party === 'VOLUNTEER' ? Math.max(notice.createdAt, accepted) : notice.createdAt
  return Date.now() - since > ACK_TIMEOUT_MS
}

// ---- Volunteer ----

export function accept(state: MockState, incident: MockIncident, offer: MockOffer) {
  const other = acceptedOffer(state, incident)
  if (other && other !== offer) {
    throw new MockError(409, 'OFFER_TAKEN', 'Another volunteer has accepted')
  }
  if (offer.status === 'EXPIRED') {
    throw new MockError(409, 'OFFER_EXPIRED', 'The offer has expired')
  }
  assertOpen(incident)
  if (offer.status !== 'ASSIGNED') throw offerClosed()
  offer.status = 'ACCEPTED'
  offer.acceptedAt = Date.now()
  incident.status = 'ASSIGNED'
  volunteerOf(state, offer).status = 'BUSY'
}

export function reject(state: MockState, incident: MockIncident, offer: MockOffer) {
  if (offer.status !== 'ASSIGNED') throw offerClosed()
  offer.status = 'REJECTED'
  search(state, incident)
}

export function arrive(offer: MockOffer) {
  assertAccepted(offer)
  offer.arrivedAt ??= Date.now()
}

export function reportWorse(incident: MockIncident, offer: MockOffer) {
  assertAccepted(offer)
  incident.victimWorseAt = Date.now()
  incident.victimWorseSeenAt = null
}

export function volunteerCancels(state: MockState, incident: MockIncident, offer: MockOffer) {
  assertAccepted(offer)
  closeOffer(state, offer, 'CANCELLED')
  addNotice(state, incident, 'INCIDENT_CHANGED', 'STAY', 'notice.volunteerChanged')
  search(state, incident)
  retryUnassigned(state)
}

export function volunteerCompletes(state: MockState, incident: MockIncident, offer: MockOffer) {
  assertAccepted(offer)
  closeIncident(state, incident, 'COMPLETED')
}

/** "I can help". Says nothing about whether the number is known. */
export function offerHelp(state: MockState, incident: MockIncident, phoneNumber: string) {
  const volunteer = state.volunteers.find((v) => v.phoneNumber === phoneNumber)
  if (!volunteer || isClosed(incident) || acceptedOffer(state, incident)) return
  if (!isFree(state, volunteer)) return
  const waiting = activeOffer(state, incident)
  if (waiting) waiting.status = 'CANCELLED'
  offerTo(state, incident, volunteer, true)
}

// ---- Dispatcher ----

function comparison(state: MockState, incident: MockIncident): RendezvousResult | null {
  if (!incident.location) return null
  const offer = activeOffer(state, incident)
  const volunteer = offer && volunteerOf(state, offer)
  const location = volunteer && positionOf(volunteer)
  return compare(
    incident.location,
    baseOf(incident)!,
    location ? { location, tier: volunteer.tier } : null,
  )
}

export function meetBlockers(state: MockState, incident: MockIncident): MeetBlocker[] {
  const blockers: MeetBlocker[] = []
  const offer = acceptedOffer(state, incident)
  const trapped = currentAnswer(state, incident, 'TRAPPED')
  if (isClosed(incident)) blockers.push('INCIDENT_CLOSED')
  if (!offer) {
    blockers.push('NO_VOLUNTEER')
  } else {
    if (volunteerOf(state, offer).tier !== 'TRANSPORTER') blockers.push('NOT_TRANSPORTER')
    if (!offer.arrivedAt) blockers.push('VOLUNTEER_NOT_ARRIVED')
  }
  if (!trapped) blockers.push('TRAPPED_NOT_ANSWERED')
  else if (isWorse('TRAPPED', trapped.value)) blockers.push('TRAPPED')
  if (!comparison(state, incident)?.meet) blockers.push('NO_MEETING_POINT')
  return blockers
}

export function options(state: MockState, incident: MockIncident): OptionsView {
  const result = comparison(state, incident)
  if (!result) throw new MockError(409, 'NO_LOCATION', 'The location is not known yet')
  return { comparison: result, meetBlockers: meetBlockers(state, incident) }
}

export function instruct(
  state: MockState,
  incident: MockIncident,
  request: { instruction: InstructionType; confirmed: boolean; answersConfirmedByVoice: boolean },
) {
  assertOpen(incident)
  if (request.instruction === 'STAY') {
    addNotice(state, incident, 'INSTRUCTION', 'STAY', 'notice.stay')
    return
  }
  if (!request.confirmed || !request.answersConfirmedByVoice) {
    throw new MockError(400, 'CONFIRMATION_REQUIRED', 'Meet needs both confirmations')
  }
  if (meetBlockers(state, incident).length) {
    throw new MockError(409, 'MEET_BLOCKED', 'Meet is not possible now')
  }
  const point = comparison(state, incident)!.meet!.meetingPoint
  addNotice(state, incident, 'INSTRUCTION', 'MEET', 'notice.meet', point)
}

export function markSeen(
  state: MockState,
  incident: MockIncident,
  request: { answerIds: number[]; victimWorse: boolean },
) {
  for (const answer of state.answers) {
    if (answer.incidentId === incident.id && request.answerIds.includes(answer.id)) {
      answer.seen = true
    }
  }
  if (request.victimWorse && incident.victimWorseAt) incident.victimWorseSeenAt = Date.now()
}
