import { runs, type Bucket, type Measure, type MetricKey } from '../../utils/analytics'
import { changeOf, formatNumber, METRIC_KEYS, METRICS } from '../../utils/analyticsText'
import { ChangeText } from './ChangeText'

export interface MetricData {
  now: Measure
  before: Measure
  buckets: Bucket[]
  bucketsBefore: Bucket[]
}

interface MetricTilesProps {
  metrics: Record<MetricKey, MetricData>
  selected: MetricKey
  onSelect: (metric: MetricKey) => void
}

/** The headline numbers. The chosen one is drawn in the chart below. */
export function MetricTiles({ metrics, selected, onSelect }: MetricTilesProps) {
  return (
    <div className="grid grid-cols-2 gap-px bg-slate-700 lg:grid-cols-4" role="group" aria-label="Number in the chart">
      {METRIC_KEYS.map((key) => {
        const { now, before, buckets } = metrics[key]
        const active = key === selected
        const change = changeOf(key, now, before)
        return (
          <div key={key} className="min-w-0 bg-slate-900 p-1.5 sm:p-2">
            <button
              type="button"
              aria-pressed={active}
              onClick={() => onSelect(key)}
              className={`flex h-full w-full items-end justify-between gap-3 rounded-lg px-2.5 py-2.5 text-left sm:px-3 ${
                active ? 'bg-sky-400/10 ring-1 ring-sky-400/40 ring-inset' : 'hover:bg-slate-800'
              }`}
            >
              <span className="min-w-0">
                <span className={`block text-sm ${active ? 'font-medium text-white' : 'text-slate-300'}`}>
                  {METRICS[key].label}
                </span>
                <span className="mt-1 block text-3xl leading-tight font-semibold tracking-tight whitespace-nowrap tabular-nums">
                  {formatNumber(key, now.value)}
                  {METRICS[key].unit && now.value !== null && (
                    <span
                      className={`text-base font-normal tracking-normal text-slate-400 ${METRICS[key].unit === '%' ? 'ml-0.5' : 'ml-1'}`}
                    >
                      {METRICS[key].unit}
                    </span>
                  )}
                </span>
                <span className="mt-1 block h-4 text-xs whitespace-nowrap text-slate-400">
                  {change && (
                    <>
                      <ChangeText change={change} /> {change.compares && 'vs prior'}
                    </>
                  )}
                </span>
              </span>
              <Sparkline buckets={buckets} active={active} />
            </button>
          </div>
        )
      })}
    </div>
  )
}

const WIDTH = 96
const HEIGHT = 36

/** Only the shape. The chart below has the axis and the values. */
function Sparkline({ buckets, active }: { buckets: Bucket[]; active: boolean }) {
  const points = buckets.flatMap(({ value }, i) => (value === null ? [] : [{ i, value }]))
  if (points.length < 2) return null
  const max = Math.max(...points.map((point) => point.value), 1)
  const x = (i: number) => 3 + (i / (buckets.length - 1)) * (WIDTH - 6)
  const y = (value: number) => HEIGHT - 3 - (value / max) * (HEIGHT - 6)
  const last = points[points.length - 1]
  return (
    <svg
      viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
      className={`hidden w-24 shrink-0 sm:block lg:hidden xl:block ${active ? 'text-sky-400' : 'text-slate-500'}`}
      aria-hidden
    >
      {runs(buckets).map((run) => (
        <polyline
          key={run[0]}
          points={run.map((i) => `${x(i)},${y(buckets[i].value ?? 0)}`).join(' ')}
          fill="none"
          stroke="currentColor"
          strokeWidth="1.5"
          strokeLinejoin="round"
        />
      ))}
      <circle cx={x(last.i)} cy={y(last.value)} r="2.5" fill="currentColor" />
    </svg>
  )
}
