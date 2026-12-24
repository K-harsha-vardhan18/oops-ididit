// What a reporter or volunteer page keeps on the device, so that it still works after a reload without
// a network: the last view from the server and the answers that were not sent yet. Session storage
// belongs to one browser tab and goes when it is closed. There is one entry, for the newest link only.
import type { AnswerValue, QuestionKey } from '../types/incident'

const KEY = 'open_link'
/** Older entries are thrown away unread. An incident does not take this long. */
const MAX_AGE_MS = 6 * 60 * 60 * 1000

export interface UnsentAnswer {
  value: AnswerValue
  answeredAt: string
}

export type UnsentAnswers = Partial<Record<QuestionKey, UnsentAnswer>>

export interface SavedLink<T> {
  token: string
  /** When the server last answered. */
  savedAt: number
  clockOffset: number
  view: T
  unsent: UnsentAnswers
}

export function readSavedLink<T>(token: string): SavedLink<T> | null {
  try {
    const saved = JSON.parse(sessionStorage.getItem(KEY) ?? 'null') as SavedLink<T> | null
    if (saved && Date.now() - saved.savedAt > MAX_AGE_MS) {
      sessionStorage.removeItem(KEY)
      return null
    }
    return saved?.token === token ? saved : null
  } catch {
    return null
  }
}

export function saveLink<T>(link: SavedLink<T>) {
  try {
    sessionStorage.setItem(KEY, JSON.stringify(link))
  } catch {
    // Storage is full or switched off. The page works, but not after a reload without a network.
  }
}

/** Call when the incident is closed or the link does not work any more. */
export function forgetLink(token: string) {
  if (readSavedLink(token)) sessionStorage.removeItem(KEY)
}
