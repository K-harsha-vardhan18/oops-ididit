import { getErrorMessage } from '../../api/client'

/** The page keeps showing the last known state, so say when it may be old. */
export function ConnectionNote({ error, updatedAt }: { error: unknown; updatedAt: number }) {
  return (
    <p
      role="alert"
      className="mb-4 rounded-md border border-red-500 bg-red-950 px-4 py-2 text-sm text-red-100"
    >
      Not up to date: {getErrorMessage(error)}.{' '}
      {updatedAt > 0 && `Last update ${new Date(updatedAt).toLocaleTimeString('en-IN', { hour12: false })}.`}
    </p>
  )
}
