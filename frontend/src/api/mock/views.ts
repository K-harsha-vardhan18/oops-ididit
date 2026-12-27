// MOCK: turns the stored state into the views the server would send.
import { QUESTIONS } from '../../types/incident'
import type {
  AmbulanceView,
  AnswerView,
  DispatcherNoticeView,
  IncidentDetail,
  IncidentSummary,
  NoticeView,
  OfferView,
  PartyRole,
  ReporterView,
  VolunteerSearchState,
  VolunteerView,
} from '../../types/incident'
import {
  acceptedOffers,
  ackKey,
  activeOffer,
  baseOf,
  currentAnswer,
  currentNotice,
  isClosed,
  isOverdue,
  isWorse,
  meetBlockers,
  meetDriver,
  noticesOf,
  offersOf,
  ownAnswers,
  positionOf,
  volunteerOf,
} from './dispatch'
import { route } from './routing'
import type { MockAnswer, MockIncident, MockNotice, MockOffer, MockState } from './state'

const iso = (time: number) => new Date(time).toISOString()
const isoOrNull = (time: number | null) => (time === null ? null : iso(time))
const now = () => iso(Date.now())

const answerView = (answer: MockAnswer): AnswerView => ({
  id: answer.id,
  question: answer.question,
  value: answer.value,
  source: answer.source,
  offerId: answer.offerId,
  answeredAt: answer.answeredAt,
  receivedAt: iso(answer.receivedAt),
  worse: isWorse(answer.question, answer.value),
  seenByDispatcher: answer.seen,
})

const currentAnswers = (state: MockState, incident: MockIncident) =>
  QUESTIONS.flatMap((question) => {
    const answer = currentAnswer(state, incident, question)
    return answer ? [answerView(answer)] : []
  })

const answersOf = (state: MockState, incident: MockIncident) =>
  state.answers.filter((a) => a.incidentId === incident.id)

/** @param offer the volunteer's offer, or null for the reporter and the ambulance */
function noticeView(
  state: MockState,
  incident: MockIncident,
  party: PartyRole,
  offer: MockOffer | null = null,
): NoticeView {
  const notice = currentNotice(state, incident)
  // Only the driver is told to drive, and where to.
  const otherIsDriving = notice.instruction === 'MEET' && offer !== null && !offer.forDriver
  return {
    id: notice.id,
    kind: notice.kind,
    instruction: notice.instruction,
    messageKey: otherIsDriving ? 'notice.meet.other' : notice.messageKey,
    meetingPoint: otherIsDriving ? null : notice.meetingPoint,
    createdAt: iso(notice.createdAt),
    acknowledged: notice.acks[ackKey(party, offer)] !== undefined,
  }
}

function searchState(state: MockState, incident: MockIncident): VolunteerSearchState {
  const accepted = acceptedOffers(state, incident)
  if (accepted.length) return accepted.some((o) => o.arrivedAt) ? 'ARRIVED' : 'ON_THE_WAY'
  if (!incident.location) return 'WAITING_FOR_LOCATION'
  return incident.status === 'UNASSIGNED' ? 'NONE_FOUND' : 'SEARCHING'
}

export function reporterView(state: MockState, incident: MockIncident): ReporterView {
  return {
    status: incident.status,
    location: incident.location,
    language: incident.reporterLanguage,
    volunteer: searchState(state, incident),
    answers: answersOf(state, incident)
      .filter((a) => a.source === 'REPORTER')
      .map(answerView),
    notice: noticeView(state, incident, 'REPORTER'),
    serverTime: now(),
  }
}

export function volunteerView(
  state: MockState,
  incident: MockIncident,
  offer: MockOffer,
): VolunteerView {
  const volunteer = volunteerOf(state, offer)
  const waiting = offer.status === 'ASSIGNED'
  const accepted = offer.status === 'ACCEPTED'
  const position = positionOf(volunteer)
  const notice = accepted ? noticeView(state, incident, 'VOLUNTEER', offer) : null
  return {
    status: offer.status,
    expiresAt: waiting ? iso(offer.expiresAt) : null,
    serverTime: now(),
    tier: volunteer.tier,
    language: volunteer.language,
    drivingMinutes:
      (waiting || accepted) && position && incident.location
        ? route(position, incident.location).minutes
        : null,
    incidentLocation: accepted ? incident.location : null,
    arrivedAt: isoOrNull(offer.arrivedAt),
    answers: accepted ? currentAnswers(state, incident) : [],
    ownAnswers: accepted ? ownAnswers(state, offer).map(answerView) : [],
    victimWorseReported: accepted && incident.victimWorseAt !== null,
    victimWorseSeen: accepted && incident.victimWorseSeenAt !== null,
    notice,
    routeToMeetingPoint:
      notice?.meetingPoint && incident.location
        ? route(incident.location, notice.meetingPoint.location).points
        : [],
  }
}

export function ambulanceView(state: MockState, incident: MockIncident): AmbulanceView {
  const base = baseOf(incident)
  const notice = noticeView(state, incident, 'AMBULANCE')
  const destination = notice.meetingPoint?.location ?? incident.location
  return {
    status: incident.status,
    base,
    incidentLocation: incident.location,
    destination,
    route: base && destination ? route(base.location, destination).points : [],
    notice,
    serverTime: now(),
  }
}

// ---- Dispatcher ----

function partiesOf(
  state: MockState,
  incident: MockIncident,
): { party: PartyRole; offer: MockOffer | null }[] {
  return [
    { party: 'REPORTER', offer: null },
    ...acceptedOffers(state, incident).map((offer) => ({ party: 'VOLUNTEER' as const, offer })),
    { party: 'AMBULANCE', offer: null },
  ]
}

function dispatcherNotice(
  state: MockState,
  incident: MockIncident,
  notice: MockNotice,
): DispatcherNoticeView {
  return {
    id: notice.id,
    kind: notice.kind,
    instruction: notice.instruction,
    messageKey: notice.messageKey,
    meetingPoint: notice.meetingPoint,
    createdAt: iso(notice.createdAt),
    acks: partiesOf(state, incident).map(({ party, offer }) => ({
      party,
      offerId: offer?.id ?? null,
      volunteerName: offer && volunteerOf(state, offer).name,
      acknowledgedAt: isoOrNull(notice.acks[ackKey(party, offer)] ?? null),
      overdue: isOverdue(state, incident, notice, party, offer),
    })),
  }
}

export function summaryView(state: MockState, incident: MockIncident): IncidentSummary {
  const breathing = currentAnswer(state, incident, 'BREATHING')
  const notice = currentNotice(state, incident)
  return {
    id: incident.id,
    status: incident.status,
    source: incident.source,
    createdAt: iso(incident.createdAt),
    location: incident.location,
    volunteer: searchState(state, incident),
    instruction: notice.instruction,
    breathingAlert: breathing ? isWorse('BREATHING', breathing.value) : false,
    victimWorseAlert: incident.victimWorseAt !== null && incident.victimWorseSeenAt === null,
    unacknowledgedAlert: partiesOf(state, incident).some(({ party, offer }) =>
      isOverdue(state, incident, notice, party, offer),
    ),
    // Not simulated here; the server works these out.
    meetProblemAlert: false,
    reporterWorseAlert: false,
    noVolunteerAlert: incident.everyoneAsked && !isClosed(incident),
    noDriverFound:
      incident.status === 'ASSIGNED' &&
      incident.location !== null &&
      !activeOffer(state, incident, 'DRIVER') &&
      !meetDriver(state, incident),
  }
}

function offerView(state: MockState, offer: MockOffer): OfferView {
  const volunteer = volunteerOf(state, offer)
  return {
    id: offer.id,
    volunteerId: volunteer.id,
    volunteerName: volunteer.name,
    phoneNumber: volunteer.phoneNumber,
    tier: volunteer.tier,
    language: volunteer.language,
    status: offer.status,
    selfRequested: offer.selfRequested,
    forNearest: offer.forNearest,
    forDriver: offer.forDriver,
    linkPath: `/v/${offer.token}`,
    offeredAt: iso(offer.offeredAt),
    expiresAt: iso(offer.expiresAt),
    acceptedAt: isoOrNull(offer.acceptedAt),
    arrivedAt: isoOrNull(offer.arrivedAt),
  }
}

export function detailView(state: MockState, incident: MockIncident): IncidentDetail {
  const viewOf = (offer: MockOffer | undefined) => (offer ? offerView(state, offer) : null)
  return {
    summary: summaryView(state, incident),
    reporterPhone: incident.reporterPhone,
    reporterLanguage: incident.reporterLanguage,
    reporterLinkPath: `/r/${incident.reporterToken}`,
    ambulanceLinkPath: `/a/${incident.ambulanceToken}`,
    ambulanceBase: baseOf(incident),
    answers: answersOf(state, incident).map(answerView),
    currentAnswers: currentAnswers(state, incident),
    offers: offersOf(state, incident).map((offer) => offerView(state, offer)),
    nearest: viewOf(activeOffer(state, incident, 'NEAREST')),
    driver: viewOf(activeOffer(state, incident, 'DRIVER')),
    meetDriver: viewOf(meetDriver(state, incident)),
    notices: noticesOf(state, incident).map((n) => dispatcherNotice(state, incident, n)),
    meetBlockers: meetBlockers(state, incident),
    spineInjuryAssumed: true,
    victimWorseAt: isoOrNull(incident.victimWorseAt),
    cancelReason: incident.cancelReason,
    serverTime: now(),
  }
}
