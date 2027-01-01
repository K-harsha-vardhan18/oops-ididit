import { en, type MessageKey } from './en'
import { hi } from './hi'
import type { Language } from '../types/incident'

export type { MessageKey }

/** Hindi stays marked as unverified until a team member has checked it. */
export const HINDI_VERIFIED = false

/** Text for a key, with {name} parts filled in. Falls back to English. */
export function translate(
  language: Language,
  key: MessageKey,
  values: Record<string, string | number> = {},
): string {
  const text: string = (language === 'HI' ? hi[key] : undefined) ?? en[key]
  return text.replace(/\{(\w+)\}/g, (whole, name: string) =>
    name in values ? String(values[name]) : whole,
  )
}

/** True if the server sent a key this version of the app knows. */
export function isMessageKey(key: string): key is MessageKey {
  return key in en
}
