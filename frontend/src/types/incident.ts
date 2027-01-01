// Matches the Java records in dto/incident and routing. Described in docs/INTERFACES.md.
// Owned by the lead. Times are ISO 8601 strings in UTC.
import type { AssignmentStatus, RequestStatus } from './index'

export type Tier = 'HELPER' | 'FIRST_AIDER' | 'TRANSPORTER'
export type Language = 'EN' | 'HI'
export type QuestionKey = 'REACTS' | 'BREATHING' | 'BLEEDING' | 'TRAPPED'
export type AnswerValue = 'YES' | 'NO' | 'NOT_SURE'
export type AnswerSource = 'REPORTER' | 'VOLUNTEER'
export type InstructionType = 'STAY' | 'MEET'
export type NoticeKind = 'INSTRUCTION' | 'INCIDENT_CHANGED' | 'CANCELLED'
export type PartyRole = 'REPORTER' | 'VOLUNTEER' | 'AMBULANCE'
export type IncidentSource = 'DISPATCHER' | 'WEB'
export type VolunteerSearchState =
  | 'WAITING_FOR_LOCATION'
  | 'SEARCHING'
  | 'NONE_FOUND'
  | 'ON_THE_WAY'
  | 'ARRIVED'
export type MeetBlocker =
  | 'INCIDENT_CLOSED'
  | 'NO_VOLUNTEER'
  | 'NOT_TRANSPORTER'
  | 'VOLUNTEER_NOT_ARRIVED'
  | 'TRAPPED'
  | 'NOT_VERIFIED'
  | 'TRAPPED_NOT_ANSWERED'
  | 'NO_MEETING_POINT'
export type NotSuggestedReason =
  | 'NO_VOLUNTEER'
  | 'NOT_TRANSPORTER'
  | 'NO_ROUTE'
  | 'VOLUNTEER_NOT_BEFORE_AMBULANCE'
  | 'GAIN_TOO_SMALL'
  | 'HOSPITAL_LATER'

export const QUESTIONS: QuestionKey[] = [
  'REACTS',
  'BREATHING',
  'BLEEDING',
  'TRAPPED',
]

export interface GeoPoint {
  latitude: number
  longitude: number
}

export interface Hospital {
  id: string
  name: string
  location: GeoPoint
}

export interface AmbulanceBase {
  id: string
  name: string
  location: GeoPoint
}

export interface MeetingPoint {
  nodeId: string
  location: GeoPoint
  label: string
}

export interface RoadLine {
  roadClass: string
  ref: string | null
  points: GeoPoint[]
}

export interface RoadMap {
  southWest: GeoPoint
  northEast: GeoPoint
  roads: RoadLine[]
  hospitals: Hospital[]
  ambulanceBases: AmbulanceBase[]
  attribution: string
}

export interface CareOption {
  firstHelperMinutes: number
  paramedicContactMinutes: number
  hospitalMinutes: number
  hospital: Hospital
  meetingPoint: MeetingPoint | null
  volunteerRoute: GeoPoint[]
  ambulanceRoute: GeoPoint[]
}

export interface RendezvousResult {
  waitOption: CareOption | null
  meet: CareOption | null
  direct: CareOption | null
  meetSuggested: boolean
  reasons: NotSuggestedReason[]
}

export interface OptionsView {
  comparison: RendezvousResult
  meetBlockers: MeetBlocker[]
}

export interface AnswerView {
  id: number
  question: QuestionKey
  value: AnswerValue
  source: AnswerSource
  /** The volunteer's offer. Null for the reporter. */
  offerId: number | null
  answeredAt: string | null
  receivedAt: string
  worse: boolean
  seenByDispatcher: boolean
}

export interface NoticeView {
  id: number
  kind: NoticeKind
  instruction: InstructionType
  messageKey: string
  meetingPoint: MeetingPoint | null
  createdAt: string
  acknowledged: boolean
}

export interface ReporterView {
  status: RequestStatus
  location: GeoPoint | null
  language: Language
  volunteer: VolunteerSearchState
  answers: AnswerView[]
  notice: NoticeView | null
  serverTime: string
}

export interface VolunteerView {
  status: AssignmentStatus
  expiresAt: string | null
  serverTime: string
  tier: Tier
  language: Language
  drivingMinutes: number | null
  incidentLocation: GeoPoint | null
  arrivedAt: string | null
  /** The answers that count, whoever gave them. */
  answers: AnswerView[]
  /** This volunteer's own newest answers. */
  ownAnswers: AnswerView[]
  victimWorseReported: boolean
  victimWorseSeen: boolean
  notice: NoticeView | null
  routeToMeetingPoint: GeoPoint[]
}

export interface AmbulanceView {
  status: RequestStatus
  base: AmbulanceBase | null
  incidentLocation: GeoPoint | null
  destination: GeoPoint | null
  route: GeoPoint[]
  notice: NoticeView | null
  serverTime: string
}

export interface IncidentSummary {
  id: number
  status: RequestStatus
  source: IncidentSource
  createdAt: string
  location: GeoPoint | null
  volunteer: VolunteerSearchState
  instruction: InstructionType
  breathingAlert: boolean
  victimWorseAlert: boolean
  unacknowledgedAlert: boolean
  /** Meet is the current instruction, but a rule no longer allows it. */
  meetProblemAlert: boolean
  /** The volunteer's answer counts, but the reporter has since given a worse one. */
  reporterWorseAlert: boolean
  /** Everyone has been asked at least once and nobody has accepted. */
  noVolunteerAlert: boolean
  /** Someone has accepted, but nobody who can drive, and no driver is being asked. */
  noDriverFound: boolean
}

export interface OfferView {
  id: number
  volunteerId: number
  volunteerName: string
  phoneNumber: string
  tier: Tier
  language: Language
  status: AssignmentStatus
  selfRequested: boolean
  /** The searches this offer counts for: one or both. */
  forNearest: boolean
  forDriver: boolean
  linkPath: string
  offeredAt: string
  expiresAt: string | null
  acceptedAt: string | null
  arrivedAt: string | null
}

export interface AckView {
  party: PartyRole
  /** Only for volunteers: each one acknowledges separately. */
  offerId: number | null
  volunteerName: string | null
  acknowledgedAt: string | null
  overdue: boolean
}

export interface DispatcherNoticeView {
  id: number
  kind: NoticeKind
  instruction: InstructionType
  messageKey: string
  meetingPoint: MeetingPoint | null
  createdAt: string
  acks: AckView[]
}

export interface IncidentDetail {
  summary: IncidentSummary
  reporterPhone: string | null
  reporterLanguage: Language
  reporterLinkPath: string
  ambulanceLinkPath: string
  ambulanceBase: AmbulanceBase | null
  answers: AnswerView[]
  currentAnswers: AnswerView[]
  offers: OfferView[]
  /** The waiting or accepted offer of each search. It can be the same one. */
  nearest: OfferView | null
  driver: OfferView | null
  /** Who would be told to drive if Meet were sent now. */
  meetDriver: OfferView | null
  notices: DispatcherNoticeView[]
  meetBlockers: MeetBlocker[]
  spineInjuryAssumed: boolean
  victimWorseAt: string | null
  cancelReason: string | null
  serverTime: string
}

/** MOCK: a simulated text message. */
export interface SmsView {
  id: number
  incidentId: number | null
  direction: 'OUTBOUND' | 'INBOUND'
  party: PartyRole | null
  phoneNumber: string | null
  body: string
  linkPath: string | null
  createdAt: string
}

export interface IncidentLink {
  token: string
  path: string
}

export interface RaiseIncidentRequest {
  location?: GeoPoint
  reporterPhone?: string
  language?: Language
}

export interface InstructionRequest {
  instruction: InstructionType
  confirmed: boolean
  answersConfirmedByVoice: boolean
  /** The newest notice on screen. If there is a newer one, the server refuses Meet. */
  noticeId?: number
}
