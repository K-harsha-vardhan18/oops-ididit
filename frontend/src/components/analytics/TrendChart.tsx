import { useState, type KeyboardEvent, type PointerEvent } from 'react'
import { useWidth } from '../../hooks/useWidth'
import { FEW, niceTicks, runs, TARGETS, type Bucket, type MetricKey } from '../../utils/analytics'
import { formatValue, METRICS, plural, shown } from '../../utils/analyticsText'

const HEIGHT = 230
const TOP = 16
const BOTTOM = 26
const LEFT = 34
const RIGHT = 14
const TIP_WIDTH = 176

interface TrendChartProps {
  metric: MetricKey
  buckets: Bucket[]
  before: Bucket[]
  span: (from: number, to: number) => string
  day: (index: number) => string
}

/** One number over time: a line for times and shares, bars for counts. */
export function TrendChart({ metric, buckets, before, span, day }: TrendChartProps) {
  const [ref, width] = useWidth<HTMLDivElement>()
  const [active, setActive] = useState<number | null>(null)

  const target = TARGETS[metric]
  const bars = metric === 'incidents'
  const values = [...buckets, ...before].flatMap(({ value }) => value ?? [])
  const ticks = niceTicks(Math.max(...values, target ?? 0, 0))
  const top = ticks[ticks.length - 1]
  const plot = Math.max(0, width - LEFT - RIGHT)
  const step = plot / buckets.length
  const x = (i: number) => LEFT + step * (i + 0.5)
  const y = (value: number) => HEIGHT - BOTTOM - (value / top) * (HEIGHT - TOP - BOTTOM)
  const labelEvery = Math.max(1, Math.ceil(62 / Math.max(step, 1)))
  const isLate = ({ value, incidents }: Bucket) =>
    target !== undefined && value !== null && incidents >= FEW && shown(metric, value) > target

  function pointAt(event: PointerEvent<HTMLDivElement>) {
    const left = event.clientX - event.currentTarget.getBoundingClientRect().left - LEFT
    setActive(Math.min(buckets.length - 1, Math.max(0, Math.floor(left / step))))
  }

  function onKeyDown(event: KeyboardEvent) {
    const last = buckets.length - 1
    const next = {
      ArrowLeft: Math.max(0, (active ?? last + 1) - 1),
      ArrowRight: Math.min(last, (active ?? -1) + 1),
      Home: 0,
      End: last,
      Escape: null,
    }[event.key]
    if (next === undefined) return
    event.preventDefault()
    setActive(next)
  }

  const current = active === null ? null : buckets[active]
  const previous = active === null ? null : before[active]

  return (
    <div>
      <div
        ref={ref}
        tabIndex={0}
        role="group"
        aria-label={`Chart: ${METRICS[metric].chart}. Use the left and right arrow keys to read the values.`}
        className="relative touch-pan-y rounded select-none"
        style={{ height: HEIGHT }}
        onPointerMove={pointAt}
        onPointerDown={pointAt}
        onPointerLeave={() => setActive(null)}
        onBlur={() => setActive(null)}
        onKeyDown={onKeyDown}
      >
        {width > 0 && (
          <svg width={width} height={HEIGHT} aria-hidden className="block text-xs">
            {ticks.map((tick) => (
              <g key={tick}>
                <line x1={LEFT} x2={width - RIGHT} y1={y(tick)} y2={y(tick)} className="stroke-slate-800" />
                <text x={LEFT - 8} y={y(tick) + 4} textAnchor="end" className="fill-slate-400 tabular-nums">
                  {tick}
                </text>
              </g>
            ))}
            {buckets.map((bucket, i) =>
              i % labelEvery === 0 ? (
                <text key={bucket.firstDay} x={x(i)} y={HEIGHT - 6} textAnchor="middle" className="fill-slate-400">
                  {day(bucket.firstDay)}
                </text>
              ) : null,
            )}
            {active !== null && (
              <line x1={x(active)} x2={x(active)} y1={TOP} y2={HEIGHT - BOTTOM} className="stroke-slate-500" />
            )}

            {bars &&
              buckets.map((bucket, i) => {
                const barWidth = Math.min(44, step * 0.6)
                const height = y(0) - y(bucket.value ?? 0)
                return (
                  <rect
                    key={bucket.firstDay}
                    x={x(i) - barWidth / 2}
                    y={y(0) - height}
                    width={barWidth}
                    height={height}
                    rx={3}
                    className={active === i ? 'fill-sky-300' : 'fill-sky-500'}
                  />
                )
              })}

            {target !== undefined && (
              <line
                x1={LEFT}
                x2={width - RIGHT}
                y1={y(target)}
                y2={y(target)}
                strokeDasharray="1 5"
                strokeLinecap="round"
                strokeWidth="2"
                className="stroke-amber-300"
              />
            )}
            {runs(before).map((points) => (
              <polyline
                key={points[0]}
                points={points.map((i) => `${x(i)},${y(before[i].value ?? 0)}`).join(' ')}
                fill="none"
                strokeWidth="1.5"
                strokeDasharray="5 4"
                className={bars ? 'stroke-slate-100' : 'stroke-slate-400'}
              />
            ))}
            {runs(before).map(
              (points) =>
                points.length === 1 && (
                  <circle
                    key={points[0]}
                    cx={x(points[0])}
                    cy={y(before[points[0]].value ?? 0)}
                    r="3"
                    className="fill-slate-400"
                  />
                ),
            )}
            {!bars &&
              runs(buckets).map((points) => (
                <polyline
                  key={points[0]}
                  points={points.map((i) => `${x(i)},${y(buckets[i].value ?? 0)}`).join(' ')}
                  fill="none"
                  strokeWidth="2.25"
                  strokeLinejoin="round"
                  className="stroke-sky-400"
                />
              ))}
            {!bars &&
              buckets.map((bucket, i) =>
                bucket.value === null ? null : isLate(bucket) ? (
                  <path
                    key={bucket.firstDay}
                    d={`M${x(i)} ${y(bucket.value) - 6.5}l6 10.5h-12z`}
                    className="fill-amber-300 stroke-slate-900"
                    strokeWidth="1.5"
                  />
                ) : (
                  <circle
                    key={bucket.firstDay}
                    cx={x(i)}
                    cy={y(bucket.value)}
                    r={active === i ? 5 : 3.5}
                    className={
                      bucket.incidents < FEW ? 'fill-slate-900 stroke-sky-400' : 'fill-sky-400 stroke-slate-900'
                    }
                    strokeWidth="1.5"
                  />
                ),
              )}
          </svg>
        )}
        {active !== null && current && (
          <div
            className="pointer-events-none absolute top-0 z-10 rounded-lg bg-slate-700 px-3 py-2 text-xs text-slate-200 shadow-lg"
            style={{
              width: TIP_WIDTH,
              left:
                x(active) + 14 + TIP_WIDTH > width
                  ? Math.max(0, x(active) - 14 - TIP_WIDTH)
                  : x(active) + 14,
            }}
          >
            <p className="text-base font-semibold text-white tabular-nums">
              {formatValue(metric, current.value)}
            </p>
            <p>{span(current.firstDay, current.lastDay)}</p>
            {!bars && <p className="tabular-nums">{plural(current.incidents, 'incident')}</p>}
            {previous && (
              <p className="mt-1 border-t border-slate-500 pt-1 tabular-nums">
                Prior: {formatValue(metric, previous.value)}
              </p>
            )}
          </div>
        )}
      </div>
      <p className="sr-only" aria-live="polite">
        {current &&
          `${span(current.firstDay, current.lastDay)}: ${formatValue(metric, current.value)}, ${plural(current.incidents, 'incident')}`}
      </p>
      <Legend metric={metric} bars={bars} buckets={buckets} late={buckets.some(isLate)} />
    </div>
  )
}

interface LegendProps {
  metric: MetricKey
  bars: boolean
  buckets: Bucket[]
  late: boolean
}

function Legend({ metric, bars, buckets, late }: LegendProps) {
  const target = TARGETS[metric]
  const few = !bars && buckets.some(({ value, incidents }) => value !== null && incidents < FEW)
  return (
    <ul className="mt-2 flex flex-wrap gap-x-5 gap-y-1 text-xs text-slate-300">
      <LegendItem label="This period">
        {bars ? (
          <rect x="7" y="1" width="8" height="10" rx="2" className="fill-sky-500" />
        ) : (
          <path d="M1 6h20" strokeWidth="2.25" className="stroke-sky-400" />
        )}
      </LegendItem>
      <LegendItem label="Prior period">
        <path
          d="M1 6h20"
          strokeWidth="1.5"
          strokeDasharray="5 3"
          className={bars ? 'stroke-slate-100' : 'stroke-slate-400'}
        />
      </LegendItem>
      {target !== undefined && (
        <LegendItem label={`Example target, ${target} min`}>
          <path d="M2 6h20" strokeWidth="2" strokeDasharray="1 5" strokeLinecap="round" className="stroke-amber-300" />
        </LegendItem>
      )}
      {late && (
        <LegendItem label="Above target">
          <path d="M11 1l6 10h-12z" className="fill-amber-300" />
        </LegendItem>
      )}
      {few && (
        <LegendItem label={`Under ${FEW} incidents`}>
          <circle cx="11" cy="6" r="3.5" strokeWidth="1.5" className="fill-slate-900 stroke-sky-400" />
        </LegendItem>
      )}
    </ul>
  )
}

function LegendItem({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <li className="flex items-center gap-2">
      <svg width="22" height="12" aria-hidden>
        {children}
      </svg>
      {label}
    </li>
  )
}
