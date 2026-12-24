import { useEffect, useRef, useState } from 'react'
import { isUnreachable } from '../api/client'
import type { Language } from '../types/incident'
import { useDeviceLanguage } from '../utils/language'

/**
 * The reporter's language. A tap changes the page at once; the server is told in the background,
 * again after each successful poll if it could not be reached.
 */
export function useReporterLanguage(
  saved: Language | undefined,
  connectedAt: number,
  save: (language: Language) => Promise<void>,
): [Language, (language: Language) => void] {
  const [deviceLanguage, setDeviceLanguage] = useDeviceLanguage()
  /** Chosen here, but not yet known to the server. */
  const [chosen, setChosen] = useState<Language | null>(null)
  const latestSave = useRef(save)
  const refused = useRef<Language | null>(null)

  useEffect(() => {
    latestSave.current = save
  })

  useEffect(() => {
    if (!chosen || !connectedAt || refused.current === chosen) return
    latestSave.current(chosen).then(
      () => setChosen((now) => (now === chosen ? null : now)),
      (error: unknown) => {
        if (!isUnreachable(error)) refused.current = chosen
      },
    )
  }, [chosen, connectedAt])

  function change(language: Language) {
    refused.current = null
    setChosen(language)
    setDeviceLanguage(language)
  }

  return [chosen ?? saved ?? deviceLanguage, change]
}
