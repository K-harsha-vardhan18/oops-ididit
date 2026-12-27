// Numbers and dates of the analytics page as text.
import { FEW, round1, type Measure, type MetricKey, type Weeks } from './analytics'

const SHORT_DATE = { timeZone: 'UTC', day: 'numeric', month: 'short' } as const
const DAY_MS = 86_400_000

export const METRIC_KEYS: MetricKey[] = ['firstHelper', 'paramedic', 'offersAccepted', 'incidents']

export const METRICS: Record<
  MetricKey,
  { label: string; chart: string; unit: string; help: string; better: 'lower' | 'higher' | null }
> = {
  firstHelper: {
    label: 'First helper',
    chart: 'Minutes to first helper, median',
    unit: 'min',
    better: 'lower',
    help: 'Minutes from the report until a volunteer or the ambulance reaches the victim. Median: half of the incidents took less.',
  },
  paramedic: {
    label: 'Paramedic',
    chart: 'Minutes to a paramedic, median',
    unit: 'min',
    better: 'lower',
    help: 'Minutes from the report until a paramedic reaches the victim, at the scene or at the meeting point. Median: half of the incidents took less.',
  },
  offersAccepted: {
    label: 'Offers accepted',
    chart: 'Offers accepted, %',
    unit: '%',
    better: 'higher',
    help: 'Share of all offers sent to volunteers that were accepted. Rejected and expired offers count as not accepted.',
  },
  incidents: {
    label: 'Incidents',
    chart: 'Incidents raised',
    unit: '',
    better: null,
    help: 'All incidents raised, from the web page or by a dispatcher.',
  },
}

export function shown(metric: MetricKey, value: number): number {
  return metric === 'firstHelper' || metric === 'paramedic' ? round1(value) : Math.round(value)
}

export function formatNumber(metric: MetricKey, value: number | null): string {
  if (value === null) return '–'
  const digits = metric === 'firstHelper' || metric === 'paramedic' ? 1 : 0
  return shown(metric, value).toLocaleString('en-IN', {
    minimumFractionDigits: digits,
  })
}

export function formatValue(metric: MetricKey, value: number | null): string {
  const number = formatNumber(metric, value)
  if (value === null || metric === 'incidents') return number
  return metric === 'offersAccepted' ? `${number}%` : `${number} min`
}

export interface Change {
  text: string
  /** False if the text makes no comparison, such as "was 2". */
  compares: boolean
  mood: 'good' | 'bad' | 'neutral'
}

/** The difference between the two numbers as shown, so that anyone can check it on the screen. */
export function changeOf(metric: MetricKey, now: Measure, before: Measure): Change | null {
  if (now.value === null || before.value === null) return null
  if (metric === 'incidents') return countChange(now.value, before.value, null)
  if (now.incidents < FEW || before.incidents < FEW) return { text: 'too few to compare', compares: false, mood: 'neutral' }
  const difference = round1(shown(metric, now.value) - shown(metric, before.value))
  if (difference === 0) return { text: 'no change', compares: true, mood: 'neutral' }
  const size = Math.abs(difference)
  const amount = metric === 'offersAccepted' ? `${size} ${size === 1 ? 'pt' : 'pts'}` : `${size.toFixed(1)} min`
  const improved = METRICS[metric].better === 'higher' ? difference > 0 : difference < 0
  return {
    text: `${difference > 0 ? '▲' : '▼'} ${amount}`,
    compares: true,
    mood: improved ? 'good' : 'bad',
  }
}

/** A percentage of a very small number is noise, so that case shows the old number. */
export function countChange(
  now: number,
  before: number,
  better: 'lower' | null,
): Change {
  if (before < FEW) return { text: `was ${before}`, compares: false, mood: 'neutral' }
  const percent = Math.round((100 * (now - before)) / before)
  if (percent === 0) return { text: 'no change', compares: true, mood: 'neutral' }
  return {
    text: `${percent > 0 ? '▲' : '▼'} ${Math.abs(percent)}%`,
    compares: true,
    mood: better === null ? 'neutral' : percent < 0 ? 'good' : 'bad',
  }
}

export const plural = (count: number, word: string) => `${count} ${word}${count === 1 ? '' : 's'}`

export const rangeLabel = (weeks: Weeks) => `${weeks} weeks`

/** Turns day numbers of the sample into dates. */
export function dayFormatter(lastDay: string, days: number) {
  const last = Date.parse(lastDay)
  const day = (index: number) =>
    new Date(last - (days - 1 - index) * DAY_MS).toLocaleDateString('en-IN', SHORT_DATE)
  return {
    day,
    span: (from: number, to: number) => (from === to ? day(from) : `${day(from)} – ${day(to)}`),
  }
}
