import type { PendingAnswers } from '../../hooks/useAnswerSender'
import type { Translate } from '../../utils/language'
import { DEMO_SMS_NUMBER, smsLink } from '../../utils/smsMessage'
import { MessageIcon } from './icons'

interface SmsFallbackProps {
  t: Translate
  pending: PendingAnswers
  /** What the text message would say. */
  message: string
}

/** MOCK: offered while an answer could not be sent. The page keeps trying by itself as well. */
export function SmsFallback({ t, pending, message }: SmsFallbackProps) {
  if (!Object.values(pending).some((answer) => answer?.canRetry)) return null
  return (
    <section className="grid gap-2 rounded-xl border-2 border-slate-700 p-3">
      <p role="status" className="text-lg leading-snug font-semibold">
        {t('offline.saved')}
      </p>
      <a
        href={smsLink(message)}
        className="flex min-h-14 w-full items-center justify-center gap-3 rounded-xl border-2 border-slate-700 bg-white px-4 py-3 text-lg font-bold active:bg-slate-200"
      >
        <MessageIcon /> {t('offline.sendSms')}
      </a>
      <p className="text-base font-semibold">{t('offline.smsDemo', { number: DEMO_SMS_NUMBER })}</p>
      <p className="font-mono text-sm break-all text-slate-700">{message}</p>
    </section>
  )
}
