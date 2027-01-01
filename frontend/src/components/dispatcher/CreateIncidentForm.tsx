import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { getErrorMessage } from '../../api/client'
import { dispatcherApi } from '../../api/dispatcher'
import type { GeoPoint, Language } from '../../types/incident'
import { inputClass } from '../../utils/styles'
import { ErrorAlert } from '../ErrorAlert'
import { Button, Field, Panel, PhoneInput } from '../ui'
import { PlacePicker } from './PlacePicker'

/** The made-up crash of docs/DEMO.md. DemoScenarioTest checks that Meet is suggested here. */
const DEMO_PLACE: GeoPoint = { latitude: 20.90441, longitude: 84.49491 }

/** For a call to 108 or 112: the reporter gets a link by simulated text message. */
export function CreateIncidentForm() {
  const navigate = useNavigate()
  const [phone, setPhone] = useState('')
  const [language, setLanguage] = useState<Language>('EN')
  const [place, setPlace] = useState<GeoPoint | null>(null)
  const create = useMutation({
    mutationFn: dispatcherApi.create,
    onSuccess: (detail) => navigate(`/dispatcher/incidents/${detail.summary.id}`),
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    create.mutate({
      reporterPhone: phone || undefined,
      language,
      location: place ?? undefined,
    })
  }

  return (
    <Panel title="New incident">
      <form onSubmit={submit} className="space-y-4">
        <ErrorAlert message={create.isError ? getErrorMessage(create.error) : ''} />
        <Field label="Caller's phone number (optional, made-up numbers only)">
          <PhoneInput value={phone} onChange={setPhone} />
        </Field>
        <Field label="Caller's language">
          <select
            value={language}
            onChange={(e) => setLanguage(e.target.value as Language)}
            className={inputClass}
          >
            <option value="EN">English</option>
            <option value="HI">Hindi</option>
          </select>
        </Field>
        <div>
          <p className="text-sm text-slate-300">
            Place (optional). Without it, the search for a volunteer waits.
          </p>
          <PlacePicker value={place} onChange={setPlace} pinLabel="Accident" />
          <Button type="button" className="mt-2" onClick={() => setPlace(DEMO_PLACE)}>
            Use the demo place (made up)
          </Button>
        </div>
        <Button type="submit" look="primary" disabled={create.isPending}>
          Create incident
        </Button>
      </form>
    </Panel>
  )
}
