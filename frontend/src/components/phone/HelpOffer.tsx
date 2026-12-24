import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { errorText } from '../../utils/errorText'
import type { Translate } from '../../utils/language'
import { BigButton } from './BigButton'
import { ActionError } from './PageStatus'

interface HelpOfferProps {
  t: Translate
  onOffer: (phoneNumber: string) => Promise<void>
}

/** "I can help", for a reporter who is a registered volunteer. */
export function HelpOffer({ t, onOffer }: HelpOfferProps) {
  const [open, setOpen] = useState(false)
  const [phone, setPhone] = useState('')
  const offer = useMutation({ mutationFn: onOffer, networkMode: 'always' })

  function submit(event: FormEvent) {
    event.preventDefault()
    offer.mutate(phone)
  }

  if (!open) return <BigButton onClick={() => setOpen(true)}>{t('reporter.help.button')}</BigButton>
  if (offer.isSuccess) {
    return (
      <p role="status" className="rounded-xl border-2 border-slate-700 p-4 text-lg font-semibold">
        {t('reporter.help.sent')}
      </p>
    )
  }
  return (
    <form onSubmit={submit} className="grid gap-3 rounded-xl border-2 border-slate-700 p-3">
      <p className="text-base">{t('reporter.help.explain')}</p>
      <label className="grid gap-1 text-lg font-bold">
        {t('reporter.help.phone')}
        <input
          required
          type="tel"
          inputMode="numeric"
          pattern="\d{10}"
          maxLength={10}
          value={phone}
          onChange={(e) => setPhone(e.target.value.replace(/\D/g, ''))}
          className="min-h-14 w-full rounded-xl border-2 border-slate-700 px-3 text-xl"
        />
      </label>
      {offer.isError && <ActionError>{t(errorText(offer.error))}</ActionError>}
      <BigButton type="submit" look="primary" disabled={offer.isPending || phone.length !== 10}>
        {t(offer.isPending ? 'status.sending' : 'reporter.help.button')}
      </BigButton>
      <BigButton onClick={() => setOpen(false)}>{t('action.back')}</BigButton>
    </form>
  )
}
