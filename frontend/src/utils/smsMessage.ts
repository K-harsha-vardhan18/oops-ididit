import { QUESTIONS, type AnswerValue, type GeoPoint, type QuestionKey } from '../types/incident'

/** MOCK: a made-up number. Nobody receives messages sent to it. */
export const DEMO_SMS_NUMBER = '0000000112'

const QUESTION_LETTER: Record<QuestionKey, string> = {
  REACTS: 'R',
  BREATHING: 'B',
  BLEEDING: 'H',
  TRAPPED: 'T',
}

const VALUE_LETTER: Record<AnswerValue, string> = { YES: 'Y', NO: 'N', NOT_SURE: '?' }

/** Very small numbers would otherwise be written like 1e-7. */
const degrees = (value: number) => (Math.abs(value) < 1e-6 ? '0' : String(value))

/** The format of docs/INTERFACES.md section 6: MTA1 <token> <latitude>,<longitude> R=Y B=N H=? T=N */
export function smsMessage(
  token: string,
  location: GeoPoint | null,
  valueOf: (question: QuestionKey) => AnswerValue | null | undefined,
): string {
  // In full, because the server treats a rounded location as a changed one.
  const place = location ? `${degrees(location.latitude)},${degrees(location.longitude)}` : '-'
  const answers = QUESTIONS.flatMap((question) => {
    const value = valueOf(question)
    return value ? [`${QUESTION_LETTER[question]}=${VALUE_LETTER[value]}`] : []
  })
  return ['MTA1', token, place, ...answers].join(' ')
}

export const smsLink = (message: string) =>
  `sms:${DEMO_SMS_NUMBER}?body=${encodeURIComponent(message)}`
