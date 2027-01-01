import type { Volunteer } from '../../types'
import { formatPlace, TIER_LABEL } from '../../utils/labels'
import { StatusBadge, volunteerStatusVariant } from '../StatusBadge'
import { Button } from '../ui'

interface VolunteerListProps {
  volunteers: Volunteer[]
  onEdit: (volunteer: Volunteer) => void
  onDelete: (volunteer: Volunteer) => void
}

export function VolunteerList({ volunteers, onEdit, onDelete }: VolunteerListProps) {
  if (!volunteers.length) return <p className="text-sm text-slate-300">No volunteers yet.</p>
  return (
    <ul className="space-y-3">
      {volunteers.map((volunteer) => (
        <li
          key={volunteer.id}
          className="rounded-lg border border-slate-700 bg-slate-900 p-4 text-sm"
        >
          <div className="flex items-start justify-between gap-3">
            <div>
              <p className="text-base font-medium">{volunteer.name}</p>
              <p className="text-slate-300">
                {TIER_LABEL[volunteer.tier]}, {volunteer.language === 'HI' ? 'Hindi' : 'English'},{' '}
                {volunteer.phoneNumber}
              </p>
              <p className="text-slate-400">
                {volunteer.hubName}.{' '}
                {volunteer.latitude !== null && volunteer.longitude !== null
                  ? `Position ${formatPlace({ latitude: volunteer.latitude, longitude: volunteer.longitude })}`
                  : 'No position, gets no offers'}
              </p>
            </div>
            <StatusBadge
              label={volunteer.status}
              variant={volunteerStatusVariant(volunteer.status)}
            />
          </div>
          <p className="mt-2 text-slate-300">
            <strong>{volunteer.verified ? 'Verified' : 'Not verified, gets no offers'}</strong>.{' '}
            {checkedText(volunteer)}
          </p>
          <div className="mt-3 flex gap-2">
            <Button onClick={() => onEdit(volunteer)}>Edit</Button>
            <Button look="danger" onClick={() => onDelete(volunteer)}>
              Delete
            </Button>
          </div>
        </li>
      ))}
    </ul>
  )
}

function checkedText(volunteer: Volunteer): string {
  const checked = [
    volunteer.phoneChecked && 'phone',
    volunteer.certificateChecked && 'certificate',
    volunteer.licenceChecked && 'licence',
    volunteer.vehicleChecked && 'vehicle',
  ].filter(Boolean)
  return checked.length ? `Checked by hand: ${checked.join(', ')}.` : 'Nothing checked by hand.'
}
