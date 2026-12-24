import { useMapEvents } from 'react-leaflet'
import type { GeoPoint } from '../../types/incident'
import { BaseMap } from './BaseMap'

interface PinMapProps {
  value: GeoPoint | null
  onChange: (location: GeoPoint) => void
  mapLabel: string
  pinLabel: string
  className?: string
}

function TapListener({ onTap }: { onTap: (location: GeoPoint) => void }) {
  useMapEvents({
    click: (event) => {
      const { lat, lng } = event.latlng.wrap()
      onTap({ latitude: Number(lat.toFixed(6)), longitude: Number(lng.toFixed(6)) })
    },
  })
  return null
}

/** A map where one tap places the pin. Works without the device's location. */
export function PinMap({ value, onChange, mapLabel, pinLabel, className }: PinMapProps) {
  return (
    <BaseMap
      label={mapLabel}
      places={value ? [{ location: value, label: pinLabel }] : []}
      className={className}
    >
      <TapListener onTap={onChange} />
    </BaseMap>
  )
}
