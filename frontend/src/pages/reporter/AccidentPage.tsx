import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { publicApi } from '../../api/public'
import { isUnreachable } from '../../api/client'
import { BigButton } from '../../components/phone/BigButton'
import { CallButton } from '../../components/phone/CallButton'
import { WarningIcon } from '../../components/phone/icons'
import { ActionError } from '../../components/phone/PageStatus'
import { PhonePage } from '../../components/phone/PhonePage'
import { errorText } from '../../utils/errorText'
import { translator, useDeviceLanguage } from '../../utils/language'

/** Entry point for QR stickers: call 112, or raise an incident with one tap. */
export function AccidentPage() {
  const navigate = useNavigate()
  const [language, setLanguage] = useDeviceLanguage()
  const t = translator(language)
  const raise = useMutation({
    mutationFn: () => publicApi.raiseIncident({ language }),
    networkMode: 'always',
    onSuccess: (link) => navigate(link.path, { replace: true }),
  })

  return (
    <PhonePage t={t} language={language} onLanguage={setLanguage} callButton={false}>
      <h1 className="text-3xl font-bold">{t('accident.title')}</h1>
      <p className="text-xl font-semibold">{t('accident.callFirst')}</p>
      <CallButton t={t} large />
      <BigButton
        look="dark"
        className="min-h-28 text-3xl"
        disabled={raise.isPending}
        onClick={() => raise.mutate()}
      >
        <WarningIcon className="h-10 w-10" />
        {t(raise.isPending ? 'status.sending' : 'accident.button')}
      </BigButton>
      {raise.isError && (
        <ActionError>
          {t(isUnreachable(raise.error) ? 'safety.contactLost' : errorText(raise.error))}
        </ActionError>
      )}
      <p className="rounded-xl border-4 border-amber-600 bg-amber-100 p-4 text-xl font-bold">
        {t('safety.doNotMove')}
      </p>
    </PhonePage>
  )
}
