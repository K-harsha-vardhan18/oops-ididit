import { FEW, niceTicks, TARGETS, type PlaceRow } from '../../utils/analytics'
import { formatNumber } from '../../utils/analyticsText'
import { Panel } from '../ui'
import { HelpTip } from './HelpTip'

interface PlacesPanelProps {
  rows: PlaceRow[]
  names: string[]
  selected: number | null
  onSelect: (place: number | null) => void
}

/** Slowest places first. Choosing one filters the whole page. */
export function PlacesPanel({ rows, names, selected, onSelect }: PlacesPanelProps) {
  const target = TARGETS.firstHelper ?? 0
  const ticks = niceTicks(Math.max(target, ...rows.map((row) => row.value ?? 0)))
  const max = ticks[ticks.length - 1]
  return (
    <Panel
      title="First helper by place"
      aside={
        <span className="flex items-center gap-4 text-xs text-slate-300">
          <span className="flex items-center gap-2">
            <span className="h-3 w-0.5 bg-amber-300" /> {target} min
          </span>
          <HelpTip about="First helper by place">
            Median minutes, slowest first. The last column is the number of incidents. The line is
            an example target. Places with fewer than {FEW} incidents are grey and never flagged.
          </HelpTip>
        </span>
      }
    >
      <ul className="-mx-2 -my-1">
        {rows.map((row) => {
          const active = row.place === selected
          const few = row.incidents < FEW
          return (
            <li key={row.place}>
              <button
                type="button"
                aria-pressed={active}
                onClick={() => onSelect(active ? null : row.place)}
                className={`grid min-h-11 w-full grid-cols-[6.5rem_1fr_4rem_2rem] items-center gap-3 rounded-md px-2 text-left text-sm sm:min-h-9 ${
                  active ? 'bg-sky-400/10 ring-1 ring-sky-400/40 ring-inset' : 'hover:bg-slate-800'
                }`}
              >
                <span className={few ? 'text-slate-400' : ''}>{names[row.place]}</span>
                <span className="relative h-2.5 rounded-full bg-slate-800">
                  <span
                    className={`absolute inset-y-0 left-0 rounded-full ${
                      row.overTarget ? 'bg-amber-400' : few ? 'bg-slate-600' : 'bg-sky-500'
                    }`}
                    style={{ width: `${(100 * (row.value ?? 0)) / max}%` }}
                  />
                  <span
                    className="absolute -top-1 -bottom-1 w-0.5 bg-amber-300"
                    style={{ left: `${(100 * target) / max}%` }}
                  />
                </span>
                <span
                  className={`flex items-center justify-end gap-1.5 tabular-nums ${
                    row.overTarget ? 'font-semibold text-amber-200' : few ? 'text-slate-400' : ''
                  }`}
                >
                  {row.overTarget && <LateIcon />}
                  {formatNumber('firstHelper', row.value)}
                  <span className="sr-only"> minutes,</span>
                </span>
                <span className="text-right text-slate-400 tabular-nums">
                  {row.incidents}
                  <span className="sr-only"> incidents</span>
                </span>
              </button>
            </li>
          )
        })}
      </ul>
    </Panel>
  )
}

function LateIcon() {
  return (
    <svg viewBox="0 0 12 12" className="size-3 fill-amber-300" role="img" aria-label="Above target:">
      <path d="M6 1l5.5 10H.5z" />
    </svg>
  )
}
