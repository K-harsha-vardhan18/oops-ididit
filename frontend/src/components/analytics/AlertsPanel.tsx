import { ALERTS } from '../../utils/analytics'
import { countChange } from '../../utils/analyticsText'
import { Panel } from '../ui'
import { ChangeText } from './ChangeText'
import { HelpTip } from './HelpTip'

/** The console's red tags, most frequent first. */
export function AlertsPanel({ now, before }: { now: number[]; before: number[] }) {
  const max = Math.max(...now, 1)
  const rows = ALERTS.map((name, i) => ({ name, now: now[i], before: before[i] })).sort(
    (a, b) => b.now - a.now,
  )
  return (
    <Panel
      title="Alerts to the dispatcher"
      aside={
        <span className="flex items-center gap-4 text-xs text-slate-300">
          vs prior
          <HelpTip about="Alerts to the dispatcher">
            Incidents with each red alert of the console. One incident can have several. “Was” shows
            the earlier number where it is too small for a percentage.
          </HelpTip>
        </span>
      }
    >
      <ul className="space-y-4">
        {rows.map((row) => (
          <li key={row.name} className="text-sm">
            <div className="flex items-baseline justify-between gap-3">
              <span>{row.name}</span>
              <span className="tabular-nums">
                <span className="font-medium">{row.now}</span>
                <span className="ml-2 inline-block w-20 text-right text-xs">
                  <ChangeText change={countChange(row.now, row.before, 'lower')} />
                </span>
              </span>
            </div>
            <div className="mt-1.5 h-1.5 rounded-full bg-slate-800">
              <div className="h-full rounded-full bg-sky-500" style={{ width: `${(100 * row.now) / max}%` }} />
            </div>
          </li>
        ))}
      </ul>
    </Panel>
  )
}
