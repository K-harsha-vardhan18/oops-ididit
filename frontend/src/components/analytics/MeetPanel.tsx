import { FEW, niceTicks, type meetTimes } from '../../utils/analytics'
import { formatNumber, plural } from '../../utils/analyticsText'
import { Panel } from '../ui'
import { HelpTip } from './HelpTip'

/** Meet beside what the app had estimated for the other two options. Direct is only a comparison. */
export function MeetPanel({ times }: { times: ReturnType<typeof meetTimes> }) {
  const { incidents, paramedic, hospital } = times
  const ticks = niceTicks(Math.max(paramedic.wait, hospital.wait, hospital.meet, hospital.direct))
  const max = ticks[ticks.length - 1]
  return (
    <Panel
      title="When Meet was sent"
      aside={
        <span className="flex items-center gap-4 text-xs text-slate-300 tabular-nums">
          {plural(incidents, 'incident')}
          <HelpTip about="When Meet was sent">
            Median minutes after the report, only for incidents where Meet was sent. Wait and Direct
            are estimates for the same incidents. Direct, driving straight to a hospital, is a
            comparison only and is never an instruction.
          </HelpTip>
        </span>
      }
    >
      {incidents < FEW ? (
        <p className="py-6 text-sm text-slate-300">
          {incidents === 0 ? 'Meet was not sent in this period.' : 'Too few to compare.'} Times
          appear from {FEW} incidents.
        </p>
      ) : (
        <div className="space-y-5">
          <Group title="To a paramedic" max={max} rows={[['Meet', paramedic.meet], ['Wait, est.', paramedic.wait]]} />
          <Group
            title="To a hospital"
            max={max}
            rows={[
              ['Meet', hospital.meet],
              ['Wait, est.', hospital.wait],
              ['Direct, est.', hospital.direct],
            ]}
          />
        </div>
      )}
    </Panel>
  )
}

function Group({ title, rows, max }: { title: string; rows: [string, number][]; max: number }) {
  return (
    <div>
      <h3 className="mb-2 text-xs text-slate-400">{title}</h3>
      <ul className="space-y-2">
        {rows.map(([label, minutes]) => (
          <li key={label} className="grid grid-cols-[5.5rem_1fr_4rem] items-center gap-3 text-sm">
            <span className={label === 'Meet' ? 'font-medium' : 'text-slate-300'}>{label}</span>
            <span className="h-2.5 rounded-full bg-slate-800">
              <span
                className={`block h-full rounded-full ${label === 'Meet' ? 'bg-sky-500' : 'bg-slate-500'}`}
                style={{ width: `${(100 * minutes) / max}%` }}
              />
            </span>
            <span className="text-right whitespace-nowrap tabular-nums">
              {formatNumber('paramedic', minutes)} <span className="text-slate-400">min</span>
            </span>
          </li>
        ))}
      </ul>
    </div>
  )
}
