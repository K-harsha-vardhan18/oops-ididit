import { useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { volunteersApi } from '../../api/volunteers'
import { Layout } from '../../components/Layout'
import { LoadingSpinner } from '../../components/LoadingSpinner'
import {
  StatusBadge,
  volunteerStatusVariant,
} from '../../components/StatusBadge'
import { setSelectedVolunteerId } from '../../utils/volunteerSession'

export function VolunteerSelectPage() {
  const navigate = useNavigate()

  const { data: volunteers, isLoading } = useQuery({
    queryKey: ['volunteers'],
    queryFn: volunteersApi.list,
  })

  function selectVolunteer(id: number) {
    setSelectedVolunteerId(id)
    navigate('/volunteer/offers')
  }

  if (isLoading) return <Layout title="Volunteer"><LoadingSpinner /></Layout>

  return (
    <Layout title="Select Volunteer Profile">
      <p className="mb-6 text-sm text-slate-400">
        Choose your profile to view assignment offers. (No login in MVP — pick
        your name from the list.)
      </p>

      {!volunteers?.length ? (
        <p className="text-slate-500">
          No volunteers registered. Ask an admin to create one.
        </p>
      ) : (
        <ul className="space-y-3">
          {volunteers.map((v) => (
            <li key={v.id}>
              <button
                type="button"
                onClick={() => selectVolunteer(v.id)}
                className="flex w-full items-center justify-between rounded-xl border border-slate-800 bg-slate-900 p-4 text-left transition hover:border-emerald-700 hover:bg-slate-800/80"
              >
                <div>
                  <p className="font-medium">{v.name}</p>
                  <p className="text-sm text-slate-400">
                    {v.hubName} · {v.specialities.join(', ')}
                  </p>
                </div>
                <StatusBadge
                  label={v.status}
                  variant={volunteerStatusVariant(v.status)}
                />
              </button>
            </li>
          ))}
        </ul>
      )}
    </Layout>
  )
}
