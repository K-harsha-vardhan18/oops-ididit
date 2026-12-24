import { useState, type FormEvent } from 'react'
import type {
  Hub,
  Speciality,
  Volunteer,
  VolunteerStatus,
  VolunteerUpdateRequest,
} from '../../types'
import { SPECIALITIES, VOLUNTEER_STATUSES } from '../../types'
import type { Language, Tier } from '../../types/incident'
import { TIER_LABEL } from '../../utils/labels'
import { inputClass } from '../../utils/styles'
import { PlacePicker } from '../dispatcher/PlacePicker'
import { ErrorAlert } from '../ErrorAlert'
import { Button, Field, PhoneInput } from '../ui'

export type VolunteerFormState = Required<VolunteerUpdateRequest>

const EMPTY: VolunteerFormState = {
  name: '',
  phoneNumber: '',
  hubId: 0,
  specialities: ['MEDICAL'],
  status: 'AVAILABLE',
  latitude: null,
  longitude: null,
  tier: 'HELPER',
  language: 'EN',
  verified: false,
  phoneChecked: false,
  certificateChecked: false,
  licenceChecked: false,
  vehicleChecked: false,
}

const CHECKS = [
  { name: 'phoneChecked', label: 'Phone number' },
  { name: 'certificateChecked', label: 'First-aid certificate' },
  { name: 'licenceChecked', label: 'Driving licence' },
  { name: 'vehicleChecked', label: 'Vehicle' },
] as const

function formFrom(volunteer: Volunteer): VolunteerFormState {
  const { id: _id, hubName: _hubName, ...form } = volunteer
  return form
}

function problemWith(form: VolunteerFormState): string {
  if (!form.specialities.length) return 'Select at least one speciality'
  if (!form.hubId) return 'Select a hub'
  if (!/^\d{10}$/.test(form.phoneNumber)) return 'Phone number must be exactly 10 digits'
  return ''
}

interface VolunteerFormProps {
  /** The volunteer to change, or null to add one. Give the form a new `key` when this changes. */
  volunteer: Volunteer | null
  hubs: Hub[]
  saving: boolean
  error: string
  onSave: (form: VolunteerFormState) => void
  onCancel: () => void
}

export function VolunteerForm({
  volunteer,
  hubs,
  saving,
  error,
  onSave,
  onCancel,
}: VolunteerFormProps) {
  const [form, setForm] = useState(() => (volunteer ? formFrom(volunteer) : EMPTY))
  const [problem, setProblem] = useState('')
  const change = (part: Partial<VolunteerFormState>) => setForm((old) => ({ ...old, ...part }))

  function submit(event: FormEvent) {
    event.preventDefault()
    const found = problemWith(form)
    setProblem(found)
    if (!found) onSave(form)
  }

  function toggleSpeciality(speciality: Speciality) {
    change({
      specialities: form.specialities.includes(speciality)
        ? form.specialities.filter((s) => s !== speciality)
        : [...form.specialities, speciality],
    })
  }

  const position =
    form.latitude === null || form.longitude === null
      ? null
      : { latitude: form.latitude, longitude: form.longitude }

  return (
    <form onSubmit={submit} className="space-y-4">
      <ErrorAlert message={problem || error} />
      <Field label="Name (made-up names only)">
        <input
          required
          value={form.name}
          onChange={(e) => change({ name: e.target.value })}
          className={inputClass}
        />
      </Field>
      <Field label="Phone (made-up numbers only)">
        <PhoneInput
          value={form.phoneNumber}
          onChange={(phoneNumber) => change({ phoneNumber })}
        />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Tier">
          <select
            value={form.tier}
            onChange={(e) => change({ tier: e.target.value as Tier })}
            className={inputClass}
          >
            {Object.entries(TIER_LABEL).map(([tier, label]) => (
              <option key={tier} value={tier}>
                {label}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Language">
          <select
            value={form.language}
            onChange={(e) => change({ language: e.target.value as Language })}
            className={inputClass}
          >
            <option value="EN">English</option>
            <option value="HI">Hindi</option>
          </select>
        </Field>
        <Field label="Hub">
          <select
            required
            value={form.hubId || ''}
            onChange={(e) => change({ hubId: Number(e.target.value) })}
            className={inputClass}
          >
            <option value="">Select hub</option>
            {hubs.map((hub) => (
              <option key={hub.id} value={hub.id}>
                {hub.name}
              </option>
            ))}
          </select>
        </Field>
        {volunteer && (
          <Field label="Status">
            <select
              value={form.status}
              onChange={(e) => change({ status: e.target.value as VolunteerStatus })}
              className={inputClass}
            >
              {VOLUNTEER_STATUSES.map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </select>
          </Field>
        )}
      </div>

      <fieldset className="rounded-md border border-slate-700 p-3">
        <legend className="px-1 text-sm text-slate-300">Checked by hand</legend>
        <p className="mb-3 text-sm text-slate-400">
          Nothing is checked automatically. Tick a box only after a person has checked it.
        </p>
        <div className="grid gap-2 sm:grid-cols-2">
          {CHECKS.map(({ name, label }) => (
            <CheckBox
              key={name}
              label={label}
              checked={form[name]}
              onChange={(checked) => change({ [name]: checked })}
            />
          ))}
        </div>
        <div className="mt-3 border-t border-slate-700 pt-3">
          <CheckBox
            label="Verified: may get offers"
            checked={form.verified}
            onChange={(verified) => change({ verified })}
          />
        </div>
      </fieldset>

      <fieldset>
        <legend className="mb-2 text-sm text-slate-300">
          Specialities (not used for accident offers)
        </legend>
        <div className="grid gap-2 sm:grid-cols-2">
          {SPECIALITIES.map((speciality) => (
            <CheckBox
              key={speciality}
              label={speciality.replace(/_/g, ' ').toLowerCase()}
              checked={form.specialities.includes(speciality)}
              onChange={() => toggleSpeciality(speciality)}
            />
          ))}
        </div>
      </fieldset>

      <div>
        <p className="text-sm text-slate-300">
          Position. Without one, the volunteer never gets an offer.
        </p>
        <PlacePicker
          value={position}
          onChange={(place) =>
            change({ latitude: place?.latitude ?? null, longitude: place?.longitude ?? null })
          }
          pinLabel="Volunteer"
        />
      </div>

      <div className="flex gap-2">
        <Button type="submit" look="primary" disabled={saving}>
          {volunteer ? 'Save changes' : 'Add volunteer'}
        </Button>
        {volunteer && <Button onClick={onCancel}>Cancel</Button>}
      </div>
    </form>
  )
}

interface CheckBoxProps {
  label: string
  checked: boolean
  onChange: (checked: boolean) => void
}

function CheckBox({ label, checked, onChange }: CheckBoxProps) {
  return (
    <label className="flex cursor-pointer items-center gap-2 text-sm">
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-4 w-4"
      />
      {label}
    </label>
  )
}
