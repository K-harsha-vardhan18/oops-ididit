import { useCallback, useState } from 'react'
import type { Language } from '../types/incident'
import { translate, type MessageKey } from '../i18n'

const LANGUAGE_KEY = 'page_language'

export type Translate = (key: MessageKey, values?: Record<string, string | number>) => string

export const translator =
  (language: Language): Translate =>
  (key, values) =>
    translate(language, key, values)

export const otherLanguage = (language: Language): Language => (language === 'EN' ? 'HI' : 'EN')

/** Language chosen on this device, for pages where the server does not keep one. */
export function useDeviceLanguage(): [Language, (language: Language) => void] {
  const [language, setLanguage] = useState<Language>(() =>
    localStorage.getItem(LANGUAGE_KEY) === 'HI' ? 'HI' : 'EN',
  )
  const save = useCallback((next: Language) => {
    localStorage.setItem(LANGUAGE_KEY, next)
    setLanguage(next)
  }, [])
  return [language, save]
}
