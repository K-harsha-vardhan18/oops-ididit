import { useState } from 'react'
import type { GeoPoint } from '../../types/incident'
import { inputClass } from '../../utils/styles'
import { Button, Field, Panel } from '../ui'
import { PlacePicker } from './PlacePicker'

interface IncidentActionsProps {
  location: GeoPoint | null
  busy: boolean
  onLocation: (location: GeoPoint) => void
  onComplete: () => void
  onCancel: (reason: string | undefined) => void
}

export function IncidentActions({
  location,
  busy,
  onLocation,
  onComplete,
  onCancel,
}: IncidentActionsProps) {
  const [open, setOpen] = useState<'PLACE' | 'COMPLETE' | 'CANCEL' | null>(null)
  const [place, setPlace] = useState<GeoPoint | null>(null)
  const [reason, setReason] = useState('')
  const close = () => setOpen(null)

  return (
    <Panel title="Change or close">
      <div className="flex flex-wrap gap-2">
        <Button
          onClick={() => {
            setPlace(location)
            setOpen('PLACE')
          }}
        >
          {location ? 'Change place' : 'Set place'}
        </Button>
        <Button onClick={() => setOpen('COMPLETE')}>Complete</Button>
        <Button look="danger" onClick={() => setOpen('CANCEL')}>
          Cancel incident
        </Button>
      </div>

      {open === 'PLACE' && (
        <div className="mt-4 space-y-3">
          {location && (
            <p className="text-sm text-amber-100">
              Changing the place sends everyone back to Stay, and they must tap &quot;Got it&quot;
              again.
            </p>
          )}
          <PlacePicker value={place} onChange={setPlace} pinLabel="Accident" />
          <div className="flex gap-2">
            <Button
              look="primary"
              disabled={busy || !place || place === location}
              onClick={() => {
                if (place) onLocation(place)
                close()
              }}
            >
              Save place
            </Button>
            <Button onClick={close}>Back</Button>
          </div>
        </div>
      )}
      {open === 'COMPLETE' && (
        <div className="mt-4 space-y-3 text-sm">
          <p>Close this incident as completed? This cannot be undone.</p>
          <div className="flex gap-2">
            <Button look="primary" disabled={busy} onClick={onComplete}>
              Yes, complete it
            </Button>
            <Button onClick={close}>Back</Button>
          </div>
        </div>
      )}
      {open === 'CANCEL' && (
        <div className="mt-4 space-y-3 text-sm">
          <Field label="Reason (optional)">
            <input
              maxLength={200}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              className={inputClass}
            />
          </Field>
          <p>Everyone on the incident is told. This cannot be undone.</p>
          <div className="flex gap-2">
            <Button
              look="danger"
              disabled={busy}
              onClick={() => onCancel(reason.trim() || undefined)}
            >
              Yes, cancel it
            </Button>
            <Button onClick={close}>Back</Button>
          </div>
        </div>
      )}
    </Panel>
  )
}
