import { useMutation } from '@tanstack/react-query'
import { useState, type FormEvent, type ReactNode } from 'react'
import { getErrorMessage, getErrorStatus, USE_MOCK_API } from '../../api/client'
import { dispatcherApi } from '../../api/dispatcher'
import { setPin, usePin } from '../../utils/dispatcherPin'
import { ErrorAlert } from '../ErrorAlert'
import { inputClass } from '../../utils/styles'
import { Button } from '../ui'

/** Shows its content only after the right PIN. A 401 from any request brings the form back. */
export function PinGate({ children }: { children: ReactNode }) {
  const pin = usePin()
  const [entered, setEntered] = useState('')
  const check = useMutation({
    mutationFn: dispatcherApi.checkPin,
    networkMode: 'always',
    onSuccess: (_, checked) => {
      setPin(checked)
      setEntered('')
    },
  })

  if (pin) return children

  function submit(event: FormEvent) {
    event.preventDefault()
    check.mutate(entered)
  }

  const error = !check.isError
    ? ''
    : getErrorStatus(check.error) === 401
      ? 'That PIN is wrong.'
      : getErrorMessage(check.error)

  return (
    <form onSubmit={submit} className="mx-auto max-w-sm space-y-4 py-10">
      <h2 className="text-lg font-semibold">Enter the dispatcher PIN</h2>
      <p className="text-sm text-slate-400">
        {USE_MOCK_API
          ? 'This copy runs on made-up data. The PIN is 1234.'
          : 'The server prints it in its terminal, unless DISPATCHER_PIN is set.'}
      </p>
      <ErrorAlert message={error} />
      <label className="block text-sm text-slate-300">
        PIN
        <input
          required
          type="password"
          autoComplete="off"
          value={entered}
          onChange={(e) => setEntered(e.target.value)}
          className={`mt-1 ${inputClass}`}
        />
      </label>
      <Button type="submit" look="primary" disabled={check.isPending}>
        Continue
      </Button>
    </form>
  )
}
