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
  acceptedOffer,
  activeOffer,
  baseOf,
  currentAnswer,
  currentNotice,
  isOverdue,
  isWorse,
  meetBlockers,
  noticesOf,
  offersOf,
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
  offerId: null,
  answeredAt: answer.answeredAt,
  receivedAt: iso(answer.receivedAt),
  worse: isWorse(answer.question, answer.value),
  seenByDispatcher: answer.seen,
})

const answersOf = (state: MockState, incident: MockIncident) =>
  state.answers.filter((a) => a.incidentId === incident.id)

function noticeView(state: MockState, incident: MockIncident, party: PartyRole): NoticeView {
  const notice = currentNotice(state, incident)
  return {
    id: notice.id,
    kind: notice.kind,
    instruction: notice.instruction,
    messageKey: notice.messageKey,
    meetingPoint: notice.meetingPoint,
    createdAt: iso(notice.createdAt),
    acknowledged: notice.acks[party] !== undefined,
  }
}

function searchState(state: MockState, incident: MockIncident): VolunteerSearchState {
  const accepted = acceptedOffer(state, incident)
  if (accepted) return accepted.arrivedAt ? 'ARRIVED' : 'ON_THE_WAY'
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
  const notice = accepted ? noticeView(state, incident, 'VOLUNTEER') : null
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
    answers: accepted ? answersOf(state, incident).map(answerView) : [],
    ownAnswers: accepted
      ? answersOf(state, incident).filter((a) => a.source === 'VOLUNTEER').map(answerView)
      : [],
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

function partiesOf(state: MockState, incident: MockIncident): PartyRole[] {
  return acceptedOffer(state, incident)
    ? ['REPORTER', 'VOLUNTEER', 'AMBULANCE']
    : ['REPORTER', 'AMBULANCE']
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
    acks: partiesOf(state, incident).map((party) => ({
      party,
      offerId: null,
      volunteerName: null,
      acknowledgedAt: isoOrNull(notice.acks[party] ?? null),
      overdue: isOverdue(state, incident, notice, party),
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
    unacknowledgedAlert: partiesOf(state, incident).some((party) =>
      isOverdue(state, incident, notice, party),
    ),
    // Not simulated here; the server works these out.
    meetProblemAlert: false,
    reporterWorseAlert: false,
    // Simplified: the mock does not ask again after a pause, so this lasts until someone new is asked.
    noVolunteerAlert: incident.status === 'UNASSIGNED',
    noDriverFound: false,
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
    forNearest: true,
    forDriver: volunteer.tier === 'TRANSPORTER',
    linkPath: `/v/${offer.token}`,
    offeredAt: iso(offer.offeredAt),
    expiresAt: iso(offer.expiresAt),
    acceptedAt: isoOrNull(offer.acceptedAt),
    arrivedAt: isoOrNull(offer.arrivedAt),
  }
}

export function detailView(state: MockState, incident: MockIncident): IncidentDetail {
  // Not simulated yet: the mock asks one volunteer at a time, who counts for both searches.
  const active = activeOffer(state, incident)
  const activeView = active ? offerView(state, active) : null
  const driver = activeView?.forDriver ? activeView : null
  return {
    summary: summaryView(state, incident),
    reporterPhone: incident.reporterPhone,
    reporterLanguage: incident.reporterLanguage,
    reporterLinkPath: `/r/${incident.reporterToken}`,
    ambulanceLinkPath: `/a/${incident.ambulanceToken}`,
    ambulanceBase: baseOf(incident),
    answers: answersOf(state, incident).map(answerView),
    currentAnswers: QUESTIONS.flatMap((question) => {
      const answer = currentAnswer(state, incident, question)
      return answer ? [answerView(answer)] : []
    }),
    offers: offersOf(state, incident).map((offer) => offerView(state, offer)),
    nearest: activeView,
    driver,
    meetDriver: driver?.status === 'ACCEPTED' ? driver : null,
    notices: noticesOf(state, incident).map((n) => dispatcherNotice(state, incident, n)),
    meetBlockers: meetBlockers(state, incident),
    spineInjuryAssumed: true,
    victimWorseAt: isoOrNull(incident.victimWorseAt),
    cancelReason: incident.cancelReason,
    serverTime: now(),
  }
}
