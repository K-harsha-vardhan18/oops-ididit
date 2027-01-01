// MOCK state, kept in localStorage so that several windows play the same scenario.
// To start again, remove the key below in the browser's developer tools.
import type {
  AnswerSource,
  AnswerValue,
  GeoPoint,
  IncidentSource,
  InstructionType,
  Language,
  MeetingPoint,
  NoticeKind,
  QuestionKey,
  SmsView,
  Tier,
} from '../../types/incident'
import type { AssignmentStatus, Hub, RequestStatus, Volunteer } from '../../types'

const STATE_KEY = 'mock_api_state_2'
/** Set to "true" in localStorage to act as if the server cannot be reached. */
const OFFLINE_KEY = 'mock_api_offline'

export interface MockIncident {
  id: number
  status: RequestStatus
  source: IncidentSource
  createdAt: number
  location: GeoPoint | null
  reporterToken: string
  ambulanceToken: string
  reporterPhone: string | null
  reporterLanguage: Language
  baseId: string | null
  victimWorseAt: number | null
  victimWorseSeenAt: number | null
  cancelReason: string | null
  /** Start of the current round of asking again, for each search. */
  roundSince: { NEAREST: number | null; DRIVER: number | null }
  everyoneAsked: boolean
}

export interface MockOffer {
  id: number
  incidentId: number
  volunteerId: number
  token: string
  status: AssignmentStatus
  offeredAt: number
  expiresAt: number
  acceptedAt: number | null
  arrivedAt: number | null
  closedAt: number | null
  selfRequested: boolean
  /** The searches this offer counts for: one or both. */
  forNearest: boolean
  forDriver: boolean
}

export interface MockAnswer {
  id: number
  incidentId: number
  question: QuestionKey
  value: AnswerValue
  source: AnswerSource
  offerId: number | null
  answeredAt: string | null
  receivedAt: number
  seen: boolean
}

export interface MockNotice {
  id: number
  incidentId: number
  kind: NoticeKind
  instruction: InstructionType
  messageKey: string
  meetingPoint: MeetingPoint | null
  createdAt: number
  /** By ackKey() in dispatch.ts. */
  acks: Record<string, number>
}

export interface MockState {
  nextId: number
  incidents: MockIncident[]
  offers: MockOffer[]
  answers: MockAnswer[]
  notices: MockNotice[]
  sms: SmsView[]
  volunteers: Volunteer[]
  hubs: Hub[]
}

// The same made-up people as DemoDataSeeder on the server, at places on the mock map. For the demo place, the
// first aider is the nearest and Driver One is the nearest who can drive. The unverified one is never asked.
function demoVolunteer(
  id: number,
  name: string,
  hub: Hub,
  location: GeoPoint,
  tier: Tier,
  language: Language,
  verified: boolean,
): Volunteer {
  return {
    id,
    name,
    phoneNumber: String(id).padStart(10, '0'),
    status: 'AVAILABLE',
    specialities: ['MEDICAL'],
    hubId: hub.id,
    hubName: hub.name,
    ...location,
    tier,
    language,
    verified,
    phoneChecked: verified,
    certificateChecked: verified && tier !== 'HELPER',
    licenceChecked: verified && tier === 'TRANSPORTER',
    vehicleChecked: verified && tier === 'TRANSPORTER',
  }
}

function startState(): MockState {
  const west: Hub = { id: 1, name: 'Demo hub Rairakhol', latitude: 21.071, longitude: 84.341 }
  const east: Hub = { id: 2, name: 'Demo hub Angapada', latitude: 20.932, longitude: 84.546 }
  const at = (latitude: number, longitude: number) => ({ latitude, longitude })
  return {
    nextId: 100,
    incidents: [],
    offers: [],
    answers: [],
    notices: [],
    sms: [],
    hubs: [west, east],
    volunteers: [
      demoVolunteer(1, 'Demo Driver One', east, at(20.932, 84.546), 'TRANSPORTER', 'EN', true),
      demoVolunteer(2, 'Demo Driver Two', west, at(21.071, 84.341), 'TRANSPORTER', 'HI', true),
      demoVolunteer(3, 'Demo First Aider', east, at(20.87, 84.525), 'FIRST_AIDER', 'EN', true),
      demoVolunteer(4, 'Demo Helper', east, at(20.962, 84.47), 'HELPER', 'HI', true),
      demoVolunteer(5, 'Demo Unverified Driver', east, at(20.9, 84.52), 'TRANSPORTER', 'EN', false),
    ],
  }
}

export function loadState(): MockState {
  const saved = localStorage.getItem(STATE_KEY)
  return saved ? (JSON.parse(saved) as MockState) : startState()
}

export function saveState(state: MockState) {
  localStorage.setItem(STATE_KEY, JSON.stringify(state))
}

export function isMockOffline(): boolean {
  return !navigator.onLine || localStorage.getItem(OFFLINE_KEY) === 'true'
}

/** 22 characters from 128 random bits, like Tokens.newToken() on the server. */
export function newToken(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  return btoa(String.fromCharCode(...bytes))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=/g, '')
}
