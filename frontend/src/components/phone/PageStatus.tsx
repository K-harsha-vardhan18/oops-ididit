import type { Translate } from '../../utils/language'
import { WarningIcon } from './icons'

interface PageStatusProps {
  t: Translate
  notFound: boolean
  unreachable: boolean
  /**
   * False where "do not move them" does not fit: for the ambulance driver, and for people who were
   * already told to meet the ambulance.
   */
  withVictim?: boolean
}

/** Shown while a page has no data yet, or when its link does not work any more. */
export function PageStatus({ t, notFound, unreachable, withVictim = true }: PageStatusProps) {
  if (notFound) {
    return (
      <Message>
        <WarningIcon className="h-10 w-10" />
        <span>
          {withVictim && <span className="mb-1 block">{t('safety.contactLost')}</span>}
          {t('error.linkNotFound')}
        </span>
      </Message>
    )
  }
  if (unreachable) {
    return (
      <Message>
        <WarningIcon className="h-10 w-10" />
        <span>
          {t(withVictim ? 'safety.contactLost' : 'status.offline')}
          {withVictim && <span className="mt-1 block text-base">{t('status.offline')}</span>}
        </span>
      </Message>
    )
  }
  return (
    <p role="status" className="p-6 text-center text-lg">
      {t('status.loading')}
    </p>
  )
}

function Message({ children }: { children: React.ReactNode }) {
  return (
    <p
      role="alert"
      className="flex items-center gap-3 rounded-xl border-4 border-red-700 bg-red-50 p-4 text-xl font-bold"
    >
      {children}
    </p>
  )
}

export function ActionError({ children }: { children: React.ReactNode }) {
  return (
    <p
      role="alert"
      className="flex items-center gap-2 rounded-xl border-2 border-red-700 bg-red-50 p-3 text-base font-bold"
    >
      <WarningIcon /> {children}
    </p>
  )
}
