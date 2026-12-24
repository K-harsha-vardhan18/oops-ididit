import { useState } from 'react'
import type { Translate } from '../../utils/language'
import type { MessageKey } from '../../i18n'
import { BigButton } from './BigButton'

interface ConfirmButtonProps {
  t: Translate
  label: MessageKey
  /** Shown above Yes and No after the first tap. */
  question: MessageKey
  disabled?: boolean
  onConfirm: () => void
}

/** For actions that end something: the first tap only asks. */
export function ConfirmButton({ t, label, question, disabled, onConfirm }: ConfirmButtonProps) {
  const [asking, setAsking] = useState(false)
  if (!asking) {
    return (
      <BigButton disabled={disabled} onClick={() => setAsking(true)}>
        {t(label)}
      </BigButton>
    )
  }
  return (
    <div role="group" aria-label={t(question)} className="rounded-xl border-2 border-slate-900 p-3">
      <p className="mb-3 text-lg font-bold">{t(question)}</p>
      <div className="grid grid-cols-2 gap-3">
        <BigButton onClick={() => setAsking(false)}>{t('answer.no')}</BigButton>
        <BigButton
          look="dark"
          disabled={disabled}
          onClick={() => {
            setAsking(false)
            onConfirm()
          }}
        >
          {t('answer.yes')}
        </BigButton>
      </div>
    </div>
  )
}
