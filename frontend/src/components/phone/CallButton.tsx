import type { Translate } from '../../utils/language'
import { PhoneIcon } from './icons'

export function CallButton({ t, large = false }: { t: Translate; large?: boolean }) {
  return (
    <a
      href="tel:112"
      className={`flex w-full items-center justify-center gap-3 rounded-xl bg-red-700 px-4 font-bold text-white active:bg-red-900 ${
        large ? 'min-h-28 text-3xl' : 'min-h-16 text-2xl'
      }`}
    >
      <PhoneIcon className={large ? 'h-10 w-10' : 'h-7 w-7'} />
      {t('action.call112')}
    </a>
  )
}
