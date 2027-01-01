import type { Change } from '../../utils/analyticsText'

const COLOURS = { good: 'text-emerald-300', bad: 'text-red-300', neutral: 'text-slate-400' }
const SPOKEN = { good: ', better', bad: ', worse', neutral: '' }

export function ChangeText({ change }: { change: Change }) {
  return (
    <span className={`whitespace-nowrap tabular-nums ${COLOURS[change.mood]}`}>
      {change.text}
      <span className="sr-only">{SPOKEN[change.mood]}</span>
    </span>
  )
}
