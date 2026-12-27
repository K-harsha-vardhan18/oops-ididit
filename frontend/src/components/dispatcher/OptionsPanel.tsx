import { useState } from 'react'
import type {
  CareOption,
  IncidentDetail,
  OptionsView,
  RendezvousResult,
} from '../../types/incident'
import { BaseMap, type MapPlace, type MapRoute } from '../map/BaseMap'
import { MockLabel } from '../MockLabel'
import { Panel } from '../ui'

type OptionName = 'WAIT' | 'MEET' | 'DIRECT'

const OPTIONS: { name: OptionName; label: string; note: string }[] = [
  { name: 'WAIT', label: 'Wait', note: 'the ambulance drives to the accident' },
  { name: 'MEET', label: 'Meet', note: 'the driver takes the victim toward the ambulance' },
  { name: 'DIRECT', label: 'Direct', note: 'comparison only, never an instruction' },
]

const VOLUNTEER_COLOR = '#c2410c'
const AMBULANCE_COLOR = '#1d4ed8'

function pick(comparison: RendezvousResult, name: OptionName): CareOption | null {
  if (name === 'WAIT') return comparison.waitOption
  return name === 'MEET' ? comparison.meet : comparison.direct
}

interface OptionsPanelProps {
  detail: IncidentDetail
  options: OptionsView | undefined
}

/** Times for Wait, Meet and Direct, and the chosen one on the map. */
export function OptionsPanel({ detail, options }: OptionsPanelProps) {
  // Wait is shown first. Showing another option here is not a decision.
  const [shown, setShown] = useState<OptionName>('WAIT')
  const comparison = options?.comparison
  const option = comparison ? pick(comparison, shown) : null
  const { nearest, driver } = detail

  return (
    <Panel
      title="Wait, Meet and Direct"
      aside={<MockLabel>volunteer and ambulance positions</MockLabel>}
    >
      {comparison ? (
        <OptionsTable comparison={comparison} shown={shown} onShow={setShown} />
      ) : (
        <p className="mb-4 text-sm text-slate-300">
          {detail.summary.location
            ? 'The times are not available.'
            : 'The times appear when the place of the accident is known.'}
        </p>
      )}
      {comparison && nearest && driver && nearest.id !== driver.id && (
        <p className="mb-4 text-sm text-slate-300">
          The times count only the driver, {driver.volunteerName}. The nearest volunteer,{' '}
          {nearest.volunteerName}, can be there sooner.
        </p>
      )}
      <BaseMap
        label={`Map showing ${shown.toLowerCase()}`}
        places={placesOf(detail, option, shown)}
        routes={option ? routesOf(option) : []}
        className="h-96 rounded-md"
      />
      <p className="mt-2 flex flex-wrap gap-x-6 text-xs text-slate-300">
        <LineKey color={VOLUNTEER_COLOR} dashed>
          Driver&apos;s vehicle
        </LineKey>
        <LineKey color={AMBULANCE_COLOR}>Ambulance</LineKey>
      </p>
    </Panel>
  )
}

interface OptionsTableProps {
  comparison: RendezvousResult
  shown: OptionName
  onShow: (name: OptionName) => void
}

function OptionsTable({ comparison, shown, onShow }: OptionsTableProps) {
  return (
    <>
      <table className="w-full text-left text-sm">
        <thead className="text-slate-400">
          <tr>
            <th scope="col" className="pr-3 pb-2 font-medium">Show on map</th>
            <th scope="col" className="pr-3 pb-2 text-right font-medium">First helper</th>
            <th scope="col" className="pr-3 pb-2 text-right font-medium">Paramedic</th>
            <th scope="col" className="pr-3 pb-2 text-right font-medium">Hospital</th>
            <th scope="col" className="pb-2 font-medium">Which hospital</th>
          </tr>
        </thead>
        <tbody>
          {OPTIONS.map(({ name, label, note }) => {
            const option = pick(comparison, name)
            return (
              <tr key={name} className="border-t border-slate-800 align-top">
                <th scope="row" className="py-2 pr-3 font-normal">
                  <label className="flex cursor-pointer gap-2">
                    <input
                      type="radio"
                      name="shown-option"
                      checked={shown === name}
                      onChange={() => onShow(name)}
                    />
                    <span>
                      <span className="font-semibold">{label}</span>
                      <span className="block text-xs text-slate-400">{note}</span>
                    </span>
                  </label>
                </th>
                <Minutes value={option?.firstHelperMinutes} />
                <Minutes value={option?.paramedicContactMinutes} />
                <Minutes value={option?.hospitalMinutes} />
                <td className="py-2 text-slate-300">{option?.hospital.name ?? 'Not available'}</td>
              </tr>
            )
          })}
        </tbody>
      </table>
      <p className="mt-2 mb-4 text-xs text-slate-400">
        Minutes after the accident was reported. These are estimates from assumed speeds and
        delays, not measurements, and they do not follow the vehicles.
      </p>
    </>
  )
}

function Minutes({ value }: { value: number | undefined }) {
  return (
    <td className="py-2 pr-3 text-right text-base font-semibold tabular-nums">
      {value === undefined ? '–' : Math.round(value)}
    </td>
  )
}

function placesOf(
  detail: IncidentDetail,
  option: CareOption | null,
  shown: OptionName,
): MapPlace[] {
  const places: MapPlace[] = []
  if (detail.summary.location) {
    places.push({ location: detail.summary.location, label: 'Accident' })
  }
  if (detail.ambulanceBase && shown !== 'DIRECT') {
    places.push({ location: detail.ambulanceBase.location, label: 'Ambulance start' })
  }
  if (option?.meetingPoint) {
    places.push({ location: option.meetingPoint.location, label: 'Meeting point' })
  }
  if (option && shown !== 'MEET') {
    places.push({ location: option.hospital.location, label: 'Hospital' })
  }
  return places
}

const routesOf = (option: CareOption): MapRoute[] => [
  { points: option.ambulanceRoute, color: AMBULANCE_COLOR },
  { points: option.volunteerRoute, color: VOLUNTEER_COLOR, dashed: true },
]

function LineKey({
  color,
  dashed,
  children,
}: {
  color: string
  dashed?: boolean
  children: React.ReactNode
}) {
  return (
    <span className="flex items-center gap-2">
      <svg width="32" height="6" aria-hidden="true" className="rounded-sm bg-slate-200">
        <line
          x1="0"
          y1="3"
          x2="32"
          y2="3"
          stroke={color}
          strokeWidth="5"
          strokeDasharray={dashed ? '7 4' : undefined}
        />
      </svg>
      {children}
    </span>
  )
}
