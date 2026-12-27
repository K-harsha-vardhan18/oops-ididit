// MOCK dispatch rules, following docs/INTERFACES.md sections 3 to 5.
import type {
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
import {
  newToken,
  type MockAnswer,
  type MockIncident,
  type MockNotice,
  type MockOffer,
  type MockState,
} from './state'

const OFFER_TIMEOUT_MS = 30_000
const ACK_TIMEOUT_MS = 30_000
const RETRY_AFTER_MS = 120_000
const MAX_ASKS = 3

export type SearchType = 'NEAREST' | 'DRIVER'

export const isClosed = (incident: MockIncident) =>
  incident.status === 'COMPLETED' || incident.status === 'CANCELLED'

export const offersOf = (state: MockState, incident: MockIncident) =>
  state.offers.filter((o) => o.incidentId === incident.id)

export const acceptedOffers = (state: MockState, incident: MockIncident) =>
  offersOf(state, incident).filter((o) => o.status === 'ACCEPTED')

const waitingOffers = (state: MockState, incident: MockIncident) =>
  offersOf(state, incident).filter((o) => o.status === 'ASSIGNED')

const isFor = (offer: MockOffer, search: SearchType) =>
  search === 'NEAREST' ? offer.forNearest : offer.forDriver

/** The waiting or accepted offer of one search. */
export const activeOffer = (state: MockState, incident: MockIncident, search: SearchType) =>
  offersOf(state, incident).find(
    (o) => (o.status === 'ASSIGNED' || o.status === 'ACCEPTED') && isFor(o, search),
  )

/** Who would be told to drive: the driver, or else an accepted transporter who arrives later. */
export function meetDriver(state: MockState, incident: MockIncident) {
  const accepted = acceptedOffers(state, incident)
  return (
    accepted.find((o) => o.forDriver) ??
    accepted.find((o) => volunteerOf(state, o).tier === 'TRANSPORTER')
  )
}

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

/** The job that closes late offers and goes on searching. The mock runs it at every request. */
export function checkOffers(state: MockState) {
  for (const offer of state.offers) {
    if (offer.status === 'ASSIGNED' && offer.expiresAt <= Date.now()) closeOffer(state, offer, 'EXPIRED')
  }
  searchForAll(state)
}

// ---- The two searches ----

interface Candidate {
  volunteer: Volunteer
  arrival: number
}

/** Incidents nobody has accepted come first, then the oldest. */
export function searchForAll(state: MockState, newlyFreeId?: number) {
  state.incidents
    .toSorted(
      (a, b) =>
        Number(a.status === 'ASSIGNED') - Number(b.status === 'ASSIGNED') || a.createdAt - b.createdAt,
    )
    .forEach((incident) => search(state, incident, newlyFreeId))
}

function search(state: MockState, incident: MockIncident, newlyFreeId?: number) {
  if (!incident.location || isClosed(incident)) return
  const pool = poolFor(state, incident, incident.location)
  if (everyoneWasAsked(state, incident, pool)) incident.everyoneAsked = true
  for (const type of ['NEAREST', 'DRIVER'] as const) {
    if (activeOffer(state, incident, type)) continue
    const choice = choose(state, incident, type, pool, newlyFreeId)
    if (!choice) continue
    const other = type === 'NEAREST' ? 'DRIVER' : 'NEAREST'
    const others = activeOffer(state, incident, other)
      ? null
      : choose(state, incident, other, pool, newlyFreeId)
    const forBoth = others?.volunteer === choice.volunteer
    if (choice.newRound) incident.roundSince[type] = Date.now()
    if (forBoth && others.newRound) incident.roundSince[other] = Date.now()
    offerTo(state, incident, choice.volunteer, {
      selfRequested: false,
      forNearest: forBoth || type === 'NEAREST',
      forDriver: forBoth || type === 'DRIVER',
    })
  }
  if (!acceptedOffers(state, incident).length) {
    incident.status = waitingOffers(state, incident).length ? 'CREATED' : 'UNASSIGNED'
  }
}

/** Taken back before the volunteer could answer, so they never said no. */
const wasWithdrawn = (offer: MockOffer) => offer.status === 'CANCELLED' && offer.acceptedAt === null

/** Everyone who may be asked about this incident at all, now or after the pause. */
function poolFor(state: MockState, incident: MockIncident, crash: GeoPoint): Candidate[] {
  return state.volunteers.flatMap((volunteer) => {
    const position = positionOf(volunteer)
    const earlier = offersOf(state, incident).filter((o) => o.volunteerId === volunteer.id)
    const mayBeAsked =
      isFree(state, volunteer) &&
      earlier.length < MAX_ASKS &&
      earlier.every((o) => o.status === 'EXPIRED' || wasWithdrawn(o))
    return position && mayBeAsked ? [{ volunteer, arrival: volunteerArrival(position, crash) }] : []
  })
}

function choose(
  state: MockState,
  incident: MockIncident,
  type: SearchType,
  pool: Candidate[],
  newlyFreeId?: number,
): { volunteer: Volunteer; newRound: boolean } | null {
  // The other search may have asked someone in the pool a moment ago, so check again.
  const suitable = pool
    .filter((c) => isFree(state, c.volunteer) && isSuitable(state, incident, type, c))
    .toSorted((a, b) => a.arrival - b.arrival)
  const offers = offersOf(state, incident)
  const since = incident.roundSince[type]
  const hadTheirTurn = (id: number) =>
    offers.some(
      (o) =>
        o.volunteerId === id &&
        !wasWithdrawn(o) &&
        (since === null || o.closedAt === null || o.closedAt >= since),
    )
  const next = suitable.find((c) => c.volunteer.id === newlyFreeId || !hadTheirTurn(c.volunteer.id))
  if (next) return { volunteer: next.volunteer, newRound: false }

  const own = offers.filter((o) => isFor(o, type) && o.closedAt)
  const closed = (own.length ? own : offers).flatMap((o) => o.closedAt ?? [])
  const pauseIsOver = closed.length > 0 && Date.now() >= Math.max(...closed) + RETRY_AFTER_MS
  return pauseIsOver && suitable.length ? { volunteer: suitable[0].volunteer, newRound: true } : null
}

function isSuitable(
  state: MockState,
  incident: MockIncident,
  type: SearchType,
  { volunteer, arrival }: Candidate,
) {
  if (type === 'DRIVER') return canDrive(incident, volunteer)
  const driver = acceptedOffers(state, incident).find((o) => o.forDriver)
  return !driver || arrival < arrivalOf(state, incident, driver)
}

function canDrive(incident: MockIncident, volunteer: Volunteer) {
  const position = positionOf(volunteer)
  return (
    volunteer.tier === 'TRANSPORTER' &&
    position !== null &&
    volunteerArrival(position, incident.location!) <
      ambulanceArrival(baseOf(incident)!, incident.location!)
  )
}

function arrivalOf(state: MockState, incident: MockIncident, offer: MockOffer) {
  const position = positionOf(volunteerOf(state, offer))
  return position ? volunteerArrival(position, incident.location!) : Infinity
}

function everyoneWasAsked(state: MockState, incident: MockIncident, pool: Candidate[]) {
  const letOneRunOut = (id: number) =>
    offersOf(state, incident).some((o) => o.volunteerId === id && o.status === 'EXPIRED')
  return (
    !acceptedOffers(state, incident).length &&
    pool.every((c) => letOneRunOut(c.volunteer.id)) &&
    waitingOffers(state, incident).every((o) => letOneRunOut(o.volunteerId))
  )
}

/** The rules that link the searches, after someone accepted or left, or the place changed. */
function linkSearches(state: MockState, incident: MockIncident) {
  if (!incident.location) return
  const accepted = acceptedOffers(state, incident)
  if (!accepted.some((o) => o.forDriver)) {
    const able = accepted.find((o) => canDrive(incident, volunteerOf(state, o)))
    if (able) able.forDriver = true
  }
  const driver = accepted.find((o) => o.forDriver)
  for (const waiting of waitingOffers(state, incident)) {
    const sooner =
      !driver ||
      waiting.selfRequested ||
      arrivalOf(state, incident, waiting) < arrivalOf(state, incident, driver)
    keepOnlyFor(
      state,
      waiting,
      waiting.forNearest && sooner && !accepted.some((o) => o.forNearest),
      waiting.forDriver && !driver && canDrive(incident, volunteerOf(state, waiting)),
    )
  }
}

function keepOnlyFor(state: MockState, waiting: MockOffer, nearest: boolean, driver: boolean) {
  if (nearest || driver) {
    waiting.forNearest = nearest
    waiting.forDriver = driver
  } else {
    closeOffer(state, waiting, 'CANCELLED')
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
  asked: Pick<MockOffer, 'selfRequested' | 'forNearest' | 'forDriver'>,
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
    closedAt: null,
    ...asked,
  }
  state.offers.push(offer)
  sendSms(state, incident, 'VOLUNTEER', volunteer.phoneNumber, `/v/${offer.token}`)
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
    roundSince: { NEAREST: null, DRIVER: null },
    everyoneAsked: false,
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
  const accepted = acceptedOffers(state, incident)
  const changed = incident.location !== null || accepted.length > 0
  incident.location = { latitude: location.latitude, longitude: location.longitude }
  incident.baseId = nearestBase(incident.location).id
  if (changed) {
    for (const offer of accepted) offer.arrivedAt = null
    addNotice(state, incident, 'INCIDENT_CHANGED', 'STAY', 'notice.locationChanged')
  }
  linkSearches(state, incident)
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
    if (offer.status === 'ASSIGNED') closeOffer(state, offer, 'CANCELLED')
  }
  searchForAll(state)
}

function closeOffer(state: MockState, offer: MockOffer, status: AssignmentStatus) {
  if (offer.status === 'ACCEPTED') volunteerOf(state, offer).status = 'AVAILABLE'
  offer.status = status
  offer.closedAt = Date.now()
}

// ---- Answers ----

export function isWorse(question: QuestionKey, value: AnswerValue): boolean {
  if (value === 'NOT_SURE') return true
  return question === 'REACTS' || question === 'BREATHING' ? value === 'NO' : value === 'YES'
}

export function addAnswer(
  state: MockState,
  incident: MockIncident,
  offer: MockOffer | null,
  body: { question: QuestionKey; value: AnswerValue; answeredAt?: string },
) {
  assertOpen(incident)
  state.answers.push({
    id: state.nextId++,
    incidentId: incident.id,
    question: body.question,
    value: body.value,
    source: offer ? 'VOLUNTEER' : 'REPORTER',
    offerId: offer?.id ?? null,
    answeredAt: body.answeredAt ?? null,
    receivedAt: Date.now(),
    seen: false,
  })
}

/**
 * The worse one of each volunteer's newest answers, or else the reporter's newest. Someone who has left is
 * ignored only if a volunteer who is still there has answered the same question.
 */
export function currentAnswer(state: MockState, incident: MockIncident, question: QuestionKey) {
  const answers = state.answers.filter(
    (a) => a.incidentId === incident.id && a.question === question,
  )
  const newest = new Map<number, MockAnswer>()
  for (const answer of answers) {
    if (answer.offerId !== null) newest.set(volunteerIdOf(state, answer.offerId), answer)
  }
  const stillThere = offersOf(state, incident)
    .filter((o) => o.status === 'ACCEPTED' || o.status === 'COMPLETED')
    .flatMap((o) => newest.get(o.volunteerId) ?? [])
  const counting = (stillThere.length ? stillThere : [...newest.values()]).toSorted((a, b) => b.id - a.id)
  return counting.find((a) => isWorse(question, a.value)) ?? counting[0] ?? answers.at(-1)
}

const volunteerIdOf = (state: MockState, offerId: number) =>
  state.offers.find((o) => o.id === offerId)!.volunteerId

/** One volunteer's own answers, oldest first. */
export const ownAnswers = (state: MockState, offer: MockOffer) =>
  state.answers.filter(
    (a) =>
      a.incidentId === offer.incidentId &&
      a.offerId !== null &&
      volunteerIdOf(state, a.offerId) === offer.volunteerId,
  )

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

/** Each volunteer acknowledges separately. */
export const ackKey = (party: PartyRole, offer: MockOffer | null) =>
  offer ? `offer-${offer.id}` : party

export function acknowledge(
  state: MockState,
  incident: MockIncident,
  key: string,
  noticeId: number,
) {
  const notice = currentNotice(state, incident)
  if (notice.id !== noticeId) {
    throw new MockError(409, 'NOTICE_OUTDATED', 'There is a newer notice')
  }
  notice.acks[key] ??= Date.now()
}

export function isOverdue(
  state: MockState,
  incident: MockIncident,
  notice: MockNotice,
  party: PartyRole,
  offer: MockOffer | null,
): boolean {
  if (notice.acks[ackKey(party, offer)] || notice !== currentNotice(state, incident)) return false
  const isFirst = notice === noticesOf(state, incident)[0]
  if (isFirst && !offer) return false
  return Date.now() - Math.max(notice.createdAt, offer?.acceptedAt ?? 0) > ACK_TIMEOUT_MS
}

// ---- Volunteer ----

export function accept(state: MockState, incident: MockIncident, offer: MockOffer) {
  const accepted = acceptedOffers(state, incident)
  const asNearest = offer.forNearest && !accepted.some((o) => o.forNearest)
  const asDriver = offer.forDriver && !accepted.some((o) => o.forDriver)
  if (offer.status !== 'ACCEPTED' && !asNearest && !asDriver) {
    throw new MockError(409, 'OFFER_TAKEN', 'Another volunteer has accepted')
  }
  if (offer.status === 'EXPIRED') {
    throw new MockError(409, 'OFFER_EXPIRED', 'The offer has expired')
  }
  assertOpen(incident)
  if (offer.status !== 'ASSIGNED') throw offerClosed()
  Object.assign(offer, { status: 'ACCEPTED', acceptedAt: Date.now(), forNearest: asNearest, forDriver: asDriver })
  incident.status = 'ASSIGNED'
  incident.everyoneAsked = false
  volunteerOf(state, offer).status = 'BUSY'
  linkSearches(state, incident)
}

export function reject(state: MockState, incident: MockIncident, offer: MockOffer) {
  if (offer.status !== 'ASSIGNED') throw offerClosed()
  closeOffer(state, offer, 'REJECTED')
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
  linkSearches(state, incident)
  addNotice(state, incident, 'INCIDENT_CHANGED', 'STAY', 'notice.volunteerChanged')
  searchForAll(state, offer.volunteerId)
}

export function volunteerCompletes(state: MockState, incident: MockIncident, offer: MockOffer) {
  assertAccepted(offer)
  if (!offer.forDriver && currentNotice(state, incident).instruction === 'MEET') {
    throw new MockError(409, 'NOT_THE_DRIVER', 'Only the driver can finish this now')
  }
  closeIncident(state, incident, 'COMPLETED')
}

/** "I can help". Says nothing about whether the number is known. */
export function offerHelp(state: MockState, incident: MockIncident, phoneNumber: string) {
  const volunteer = state.volunteers.find((v) => v.phoneNumber === phoneNumber)
  if (!volunteer || isClosed(incident)) return
  if (acceptedOffers(state, incident).some((o) => o.forNearest)) return
  const askedThemselves = offersOf(state, incident).some(
    (o) => o.volunteerId === volunteer.id && o.selfRequested,
  )
  if (askedThemselves || !isFree(state, volunteer)) return
  for (const waiting of waitingOffers(state, incident).filter((o) => o.forNearest)) {
    keepOnlyFor(state, waiting, false, waiting.forDriver)
  }
  offerTo(state, incident, volunteer, { selfRequested: true, forNearest: true, forDriver: false })
}

// ---- Dispatcher ----

function comparison(state: MockState, incident: MockIncident): RendezvousResult | null {
  if (!incident.location) return null
  const offer =
    meetDriver(state, incident) ??
    activeOffer(state, incident, 'DRIVER') ??
    activeOffer(state, incident, 'NEAREST')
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
  const driver = meetDriver(state, incident)
  const trapped = currentAnswer(state, incident, 'TRAPPED')
  const drivers = driver && ownAnswers(state, driver).findLast((a) => a.question === 'TRAPPED')
  if (isClosed(incident)) blockers.push('INCIDENT_CLOSED')
  if (!acceptedOffers(state, incident).length) blockers.push('NO_VOLUNTEER')
  else if (!driver) blockers.push('NOT_TRANSPORTER')
  else if (!driver.arrivedAt) blockers.push('VOLUNTEER_NOT_ARRIVED')
  if (trapped && isWorse('TRAPPED', trapped.value)) blockers.push('TRAPPED')
  else if (!drivers || drivers.receivedAt < (driver.arrivedAt ?? 0)) blockers.push('TRAPPED_NOT_ANSWERED')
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
  // From now on nobody else can become the driver.
  meetDriver(state, incident)!.forDriver = true
  linkSearches(state, incident)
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
