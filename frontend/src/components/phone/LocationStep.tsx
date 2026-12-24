import { useState } from 'react'
import { useGeolocation } from '../../hooks/useGeolocation'
import type { GeoPoint } from '../../types/incident'
import type { Translate } from '../../utils/language'
import { PinMap } from '../map/PinMap'
import { BigButton } from './BigButton'
import { PinIcon } from './icons'

interface LocationStepProps {
  t: Translate
  saved: GeoPoint | null
  sending: boolean
  onLocation: (location: GeoPoint) => void
  onSkip: () => void
}

/** Share the device's location or mark the place. The map is always there as the way that works. */
export function LocationStep({ t, saved, sending, onLocation, onSkip }: LocationStepProps) {
  const [pin, setPin] = useState<GeoPoint | null>(saved)
  const { loading, error, capture } = useGeolocation(onLocation)

  return (
    <section aria-labelledby="location-title" className="grid gap-3">
      <h1 id="location-title" className="text-2xl font-bold">
        {t('location.title')}
      </h1>
      <BigButton look="primary" disabled={loading || sending} onClick={capture}>
        <PinIcon /> {t(loading ? 'status.loading' : 'location.share')}
      </BigButton>
      <p className="min-h-6 text-base font-semibold" role="status">
        {t(error ? 'location.failed' : 'location.dropPin')}
      </p>
      <PinMap
        value={pin}
        onChange={setPin}
        mapLabel={t('location.dropPin')}
        pinLabel={t('ambulance.accident')}
        className="h-72 rounded-xl border-2 border-slate-700"
      />
      <BigButton
        look="dark"
        disabled={!pin || sending}
        onClick={() => pin && onLocation(pin)}
      >
        {t(sending ? 'status.sending' : 'location.confirm')}
      </BigButton>
      <BigButton onClick={onSkip}>{t('action.next')}</BigButton>
    </section>
  )
}
