// "Are victims getting help sooner, and where is it still slow?"
//
// Layout: "Classic strip" of the dashboard-design skill. The chosen headline number drives the chart,
// and the panels below explain it. Choosing a place filters everything except the list of places.
// Where this differs from the skill: it uses the console's dark slate colours and panels, and it has
// no light theme, because the app has none.
//
// All data is MADE UP and comes with the page (scripts/make-analytics-sample.mjs). The server keeps
// its incidents in memory only, so it has no history to show.
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { AlertsPanel } from '../../components/analytics/AlertsPanel'
import { FunnelPanel } from '../../components/analytics/FunnelPanel'
import { HelpTip } from '../../components/analytics/HelpTip'
import { MeetPanel } from '../../components/analytics/MeetPanel'
import { MetricTiles, type MetricData } from '../../components/analytics/MetricTiles'
import { PlacesPanel } from '../../components/analytics/PlacesPanel'
import { TrendChart } from '../../components/analytics/TrendChart'
import { ConsoleTabs } from '../../components/dispatcher/ConsoleTabs'
import { PinGate } from '../../components/dispatcher/PinGate'
import { Layout } from '../../components/Layout'
import sample from '../../data/analytics-sample.json'
import {
  alertCounts,
  between,
  bucketDays,
  buckets,
  byPlace,
  funnel,
  measure,
  meetTimes,
  RANGES,
  TARGETS,
  toIncident,
  type MetricKey,
  type Weeks,
} from '../../utils/analytics'
import { dayFormatter, METRIC_KEYS, METRICS, rangeLabel } from '../../utils/analyticsText'

const INCIDENTS = sample.rows.map(toIncident)
const PLACES = sample.places
const END = sample.days
const { day, span } = dayFormatter(sample.lastDay, sample.days)

export function AnalyticsPage() {
  return (
    <Layout wide title="Analytics" mock="made-up incidents, not results">
      <PinGate>
        <ConsoleTabs />
        <Dashboard />
      </PinGate>
    </Layout>
  )
}

function Dashboard() {
  const [metric, setMetric] = useState<MetricKey>('firstHelper')
  const { weeks, place, setWeeks, setPlace } = useFilters()

  const start = END - weeks * 7
  const startBefore = start - weeks * 7
  const all = between(INCIDENTS, start, END)
  const chosen =
    place === null ? INCIDENTS : INCIDENTS.filter((incident) => incident.place === place)
  const now = between(chosen, start, END)
  const before = between(chosen, startBefore, start)
  const size = bucketDays(weeks, place !== null)

  const metrics = Object.fromEntries(
    METRIC_KEYS.map((key): [MetricKey, MetricData] => [
      key,
      {
        now: measure(key, now),
        before: measure(key, before),
        buckets: buckets(key, now, start, END, size),
        bucketsBefore: buckets(key, before, startBefore, start, size),
      },
    ]),
  ) as Record<MetricKey, MetricData>

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center gap-3 text-sm">
        <RangeButtons value={weeks} onChange={setWeeks} />
        <PlaceSelect value={place} onChange={setPlace} />
        <span className="text-slate-300 tabular-nums sm:ml-auto">{span(start, END - 1)} {sample.lastDay.slice(0, 4)}</span>
      </div>

      <section aria-label="Main numbers" className="rounded-lg border border-slate-700 bg-slate-900">
        <div className="overflow-hidden rounded-t-lg border-b border-slate-700">
          <MetricTiles metrics={metrics} selected={metric} onSelect={setMetric} />
        </div>
        <div className="p-4">
          <div className="mb-3 flex items-center justify-between gap-3">
            <h2 className="text-sm font-semibold">{METRICS[metric].chart}</h2>
            <HelpTip about={METRICS[metric].label}>
              {METRICS[metric].help}
              {TARGETS[metric] !== undefined && ' The target is an example. No authority has set it.'}
            </HelpTip>
          </div>
          <TrendChart
            key={`${metric} ${weeks} ${place}`}
            metric={metric}
            buckets={metrics[metric].buckets}
            before={metrics[metric].bucketsBefore}
            span={span}
            day={day}
          />
        </div>
      </section>

      <div className="grid gap-5 lg:grid-cols-2">
        <PlacesPanel
          rows={byPlace(all, PLACES.length)}
          names={PLACES}
          selected={place}
          onSelect={setPlace}
        />
        <FunnelPanel now={funnel(now)} before={funnel(before)} />
        <MeetPanel times={meetTimes(now)} />
        <AlertsPanel now={alertCounts(now)} before={alertCounts(before)} />
      </div>
    </div>
  )
}

/** Kept in the address, so a reload or a shared link shows the same view. */
function useFilters() {
  const [params, setParams] = useSearchParams()
  const weeks = RANGES.find((range) => String(range) === params.get('weeks')) ?? 12
  const place = PLACES.indexOf(params.get('place') ?? '')

  function set(name: string, value: string | null) {
    setParams(
      (old) => {
        const next = new URLSearchParams(old)
        if (value === null) next.delete(name)
        else next.set(name, value)
        return next
      },
      { replace: true, preventScrollReset: true },
    )
  }

  return {
    weeks,
    place: place === -1 ? null : place,
    setWeeks: (value: Weeks) => set('weeks', String(value)),
    setPlace: (value: number | null) => set('place', value === null ? null : PLACES[value]),
  }
}

function RangeButtons({ value, onChange }: { value: Weeks; onChange: (weeks: Weeks) => void }) {
  return (
    <div role="group" aria-label="Period" className="flex rounded-md border border-slate-600 p-0.5">
      {RANGES.map((weeks) => (
        <button
          key={weeks}
          type="button"
          aria-pressed={weeks === value}
          onClick={() => onChange(weeks)}
          className={`rounded px-3 py-1.5 ${
            weeks === value ? 'bg-slate-700 text-white' : 'text-slate-300 hover:bg-slate-800'
          }`}
        >
          {rangeLabel(weeks)}
        </button>
      ))}
    </div>
  )
}

interface PlaceSelectProps {
  value: number | null
  onChange: (place: number | null) => void
}

function PlaceSelect({ value, onChange }: PlaceSelectProps) {
  return (
    <select
      aria-label="Place"
      value={value ?? ''}
      onChange={(e) => onChange(e.target.value === '' ? null : Number(e.target.value))}
      className={`rounded-md border bg-slate-950 px-3 py-2 ${value === null ? 'border-slate-600' : 'border-sky-400'}`}
    >
      <option value="">All places</option>
      {PLACES.map((name, i) => (
        <option key={name} value={i}>
          {name}
        </option>
      ))}
    </select>
  )
}
