import type { ReactNode } from 'react'
import type { Language } from '../../types/incident'
import { otherLanguage, type Translate } from '../../utils/language'
import { CallButton } from './CallButton'

interface PhonePageProps {
  t: Translate
  language: Language
  /** Leave out where the language comes from the person's profile. */
  onLanguage?: (language: Language) => void
  /** Shows "Call 112" at the top, always in view. */
  callButton?: boolean
  children: ReactNode
}

/** Frame of the reporter, volunteer and ambulance pages: light, high contrast, one column. */
export function PhonePage({ t, language, onLanguage, callButton = true, children }: PhonePageProps) {
  return (
    <div
      lang={language === 'HI' ? 'hi' : 'en'}
      className="flex min-h-dvh flex-col bg-white text-slate-950"
    >
      {(callButton || onLanguage) && (
        <header className="sticky top-0 z-20 border-b-2 border-slate-300 bg-white">
          <div className="mx-auto flex max-w-lg items-stretch justify-end gap-2 p-2">
            {callButton && <CallButton t={t} />}
            {onLanguage && (
              <button
                type="button"
                onClick={() => onLanguage(otherLanguage(language))}
                className="min-h-14 min-w-24 shrink-0 rounded-xl border-2 border-slate-700 bg-white px-3 text-lg font-bold active:bg-slate-200"
              >
                {t('language.switch')}
              </button>
            )}
          </div>
        </header>
      )}
      <main className="mx-auto flex w-full max-w-lg grow flex-col gap-4 p-3">{children}</main>
      <footer className="mx-auto max-w-lg p-3 text-center text-sm text-slate-700">
        {t('app.name')} · {t('app.prototype')}
      </footer>
    </div>
  )
}
