// The sums behind the analytics page. No React and no data in here, so tests can run it directly.

/** One row of analytics-sample.json, in the order of its "columns". */
export interface Incident {
  day: number
  place: number
  offers: number
  /** How far it got: 0 raised, 1 accepted, 2 first on scene, 3 can transport, 4 Meet sent. */
  stage: number
  alerts: number
  firstHelper: number
  paramedic: number
  hospital: number
  /** What the app estimated for Wait and Direct, also when Meet was sent. */
  waitParamedic: number
  waitHospital: number
  directHospital: number
}

export type MetricKey = 'firstHelper' | 'paramedic' | 'offersAccepted' | 'incidents'

export interface Measure {
  /** null: there is nothing to measure. */
  value: number | null
  /** How many incidents it is based on. */
  incidents: number
}

export interface Bucket extends Measure {
  firstDay: number
  lastDay: number
}

/** EXAMPLE targets in minutes. No authority has set them. */
export const TARGETS: Partial<Record<MetricKey, number>> = { firstHelper: 15, paramedic: 20 }

/** With fewer incidents than this, a middle value says little, so it is never flagged or compared. */
export const FEW = 5

export const RANGES = [4, 12, 24] as const
export type Weeks = (typeof RANGES)[number]

export const STAGES = [
  'Incidents',
  'Volunteer accepted',
  'First on scene',
  'Can transport',
  'Meet sent',
]

/** The same names as the red tags in the console. The order is the bit order in the sample. */
export const ALERTS = [
  'Not acknowledged',
  'Breathing',
  'Victim is worse',
  'Reporter: worse',
  'Meet: check now',
]

export function toIncident(row: number[]): Incident {
  const [day, place, offers, stage, alerts, firstHelper, paramedic, hospital] = row
  const [waitParamedic, waitHospital, directHospital] = row.slice(8)
  return {
    day,
    place,
    offers,
    stage,
    alerts,
    firstHelper,
    paramedic,
    hospital,
    waitParamedic,
    waitHospital,
    directHospital,
  }
}

export function median(values: number[]): number | null {
  if (values.length === 0) return null
  const sorted = [...values].sort((a, b) => a - b)
  const middle = sorted.length >> 1
  return sorted.length % 2 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2
}

export function measure(metric: MetricKey, incidents: Incident[]): Measure {
  return { value: valueOf(metric, incidents), incidents: incidents.length }
}

function valueOf(metric: MetricKey, incidents: Incident[]): number | null {
  if (metric === 'incidents') return incidents.length
  if (metric === 'offersAccepted') {
    const offers = incidents.reduce((sum, incident) => sum + incident.offers, 0)
    return offers ? (100 * incidents.filter((incident) => incident.stage > 0).length) / offers : null
  }
  return median(incidents.map((incident) => incident[metric]))
}

export const between = (incidents: Incident[], from: number, to: number) =>
  incidents.filter((incident) => incident.day >= from && incident.day < to)

/** One place has few incidents, so its points cover more days. */
export function bucketDays(weeks: Weeks, onePlace: boolean): number {
  if (weeks === 4) return onePlace ? 7 : 4
  if (weeks === 12) return onePlace ? 14 : 7
  return onePlace ? 28 : 14
}

export function buckets(
  metric: MetricKey,
  incidents: Incident[],
  from: number,
  to: number,
  size: number,
): Bucket[] {
  const result: Bucket[] = []
  for (let day = from; day < to; day += size) {
    result.push({
      firstDay: day,
      lastDay: day + size - 1,
      ...measure(metric, between(incidents, day, day + size)),
    })
  }
  return result
}

/**
 * Runs of points without a gap, as positions in the list. A period without incidents has no value,
 * so a line must stop there.
 */
export function runs(list: Bucket[]): number[][] {
  const result: number[][] = [[]]
  list.forEach(({ value }, i) => {
    if (value === null) result.push([])
    else result[result.length - 1].push(i)
  })
  return result.filter((run) => run.length > 0)
}

/** How many incidents got at least as far as each stage. */
export const funnel = (incidents: Incident[]) =>
  STAGES.map((_, stage) => incidents.filter((incident) => incident.stage >= stage).length)

export interface PlaceRow extends Measure {
  place: number
  overTarget: boolean
}

/** Slowest first. Places with too few incidents come last. */
export function byPlace(incidents: Incident[], places: number): PlaceRow[] {
  const target = TARGETS.firstHelper ?? Infinity
  return Array.from({ length: places }, (_, place) => {
    const result = measure(
      'firstHelper',
      incidents.filter((incident) => incident.place === place),
    )
    const enough = result.incidents >= FEW
    return { place, ...result, overTarget: enough && round1(result.value ?? 0) > target }
  }).sort(
    (a, b) =>
      Number(b.incidents >= FEW) - Number(a.incidents >= FEW) || (b.value ?? -1) - (a.value ?? -1),
  )
}

/** Only the incidents where Meet was sent: what happened, next to what the app had estimated. */
export function meetTimes(incidents: Incident[]) {
  const sent = incidents.filter((incident) => incident.stage === 4)
  const middle = (key: keyof Incident) => median(sent.map((incident) => incident[key])) ?? 0
  return {
    incidents: sent.length,
    paramedic: { meet: middle('paramedic'), wait: middle('waitParamedic') },
    hospital: {
      meet: middle('hospital'),
      wait: middle('waitHospital'),
      direct: middle('directHospital'),
    },
  }
}

export const alertCounts = (incidents: Incident[]) =>
  ALERTS.map((_, bit) => incidents.filter((incident) => incident.alerts & (1 << bit)).length)

export const round1 = (value: number) => Math.round(value * 10) / 10

/** 0 and evenly spaced round steps that cover the highest value. */
export function niceTicks(max: number, count = 4): number[] {
  if (!(max > 0)) return [0, 1]
  const raw = max / count
  const power = 10 ** Math.floor(Math.log10(raw))
  const step = [1, 2, 2.5, 5, 10].map((m) => m * power).find((s) => s >= raw) ?? 10 * power
  return Array.from({ length: Math.ceil(max / step) + 1 }, (_, i) => Number((i * step).toFixed(6)))
}
