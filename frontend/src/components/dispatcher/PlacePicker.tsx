import type { GeoPoint } from '../../types/incident'
import { formatPlace } from '../../utils/labels'
import { PinMap } from '../map/PinMap'
import { Button } from '../ui'

interface PlacePickerProps {
  value: GeoPoint | null
  onChange: (place: GeoPoint | null) => void
  pinLabel: string
}

export function PlacePicker({ value, onChange, pinLabel }: PlacePickerProps) {
  return (
    <div>
      <div className="mb-2 flex min-h-9 items-center justify-between gap-2 text-sm text-slate-300">
        <span>{value ? formatPlace(value) : 'Click the map to set the place.'}</span>
        {value && <Button onClick={() => onChange(null)}>Remove pin</Button>}
      </div>
      <PinMap
        value={value}
        onChange={onChange}
        mapLabel="Map for choosing a place"
        pinLabel={pinLabel}
        className="h-72 rounded-md"
      />
    </div>
  )
}
