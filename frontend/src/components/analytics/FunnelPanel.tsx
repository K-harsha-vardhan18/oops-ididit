import { STAGES } from '../../utils/analytics'
import { Panel } from '../ui'
import { HelpTip } from './HelpTip'

/** How far incidents get, as shares of all incidents. */
export function FunnelPanel({ now, before }: { now: number[]; before: number[] }) {
  const share = (counts: number[], stage: number) =>
    counts[0] ? Math.round((100 * counts[stage]) / counts[0]) : 0
  return (
    <Panel
      title="From incident to Meet"
      aside={
        <span className="flex items-center gap-4 text-xs text-slate-300">
          <span className="flex items-center gap-2">
            <span className="h-3 w-0.5 bg-slate-300" /> Prior
          </span>
          <HelpTip about="From incident to Meet">
            Each bar is a share of all incidents. First on scene: the volunteer arrives before the
            ambulance. Can transport: that volunteer may also drive a victim. Meet is suggested only
            when it saves time, so a short last bar is not a fault.
          </HelpTip>
        </span>
      }
    >
      <ol className="space-y-4">
        {STAGES.map((stage, i) => (
          <li key={stage} className="text-sm">
            <div className="flex items-baseline justify-between gap-3">
              <span>{stage}</span>
              <span className="tabular-nums">
                <span className="font-medium">{now[i]}</span>
                <span className="ml-2 inline-block w-10 text-right text-slate-400">{share(now, i)}%</span>
              </span>
            </div>
            <div className="relative mt-1.5 h-2.5 rounded-full bg-slate-800">
              <div className="h-full rounded-full bg-sky-500" style={{ width: `${share(now, i)}%` }} />
              {i > 0 && before[0] > 0 && (
                <span
                  className="absolute -top-1 -bottom-1 w-0.5 bg-slate-300"
                  style={{ left: `${share(before, i)}%` }}
                />
              )}
            </div>
            {i > 0 && <span className="sr-only">Prior period: {share(before, i)}%</span>}
          </li>
        ))}
      </ol>
    </Panel>
  )
}
