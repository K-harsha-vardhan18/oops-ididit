// Matches InboundSmsRequest and InboundSmsResult in dto/incident.
import type { AnswerValue, GeoPoint, PartyRole, QuestionKey } from './incident'

/** MOCK: a simulated incoming text message. */
export interface InboundSmsRequest {
  from: string
  body: string
}

/** MOCK: what the server read from it. */
export interface InboundSmsResult {
  party: PartyRole
  /** Read, but never used, if it came from a volunteer. */
  location: GeoPoint | null
  answers: { question: QuestionKey; value: AnswerValue }[]
}
