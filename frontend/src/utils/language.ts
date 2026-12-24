import { useCallback, useState } from 'react'
import type { Language } from '../types/incident'
import { translate, type MessageKey } from '../i18n'

export type Translate = (key: MessageKey, values?: Record<string, string | number>) => string

export const translator =
  (language: Language): Translate =>
  (key, values) =>
    translate(language, key, values)

export const otherLanguage = (language: Language): Language => (language === 'EN' ? 'HI' : 'EN')

/**
 * Language chosen on this device, for pages where the server does not keep one. The ambulance has its
 * own, so that a demo with all pages in one browser does not mix them.
 */
export function useDeviceLanguage(who: 'person' | 'ambulance' = 'person'): [Language, (language: Language) => void] {
  const key = `${who}_language`
  const [language, setLanguage] = useState<Language>(() =>
    localStorage.getItem(key) === 'HI' ? 'HI' : 'EN',
  )
  const save = useCallback((next: Language) => {
    localStorage.setItem(key, next)
    setLanguage(next)
  }, [key])
  return [language, save]
}
