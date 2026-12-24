import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { getErrorMessage } from '../../api/client'
import { dispatcherApi } from '../../api/dispatcher'
import type { InboundSmsResult } from '../../types/sms'
import { ANSWER_LABEL, formatPlace, PARTY_LABEL, QUESTION_LABEL } from '../../utils/labels'
import { inputClass } from '../../utils/styles'
import { ErrorAlert } from '../ErrorAlert'
import { MockLabel } from '../MockLabel'
import { Button, Field, Panel, PhoneInput } from '../ui'

/** MOCK: does by hand what a real SMS service would do, so the message format can be tried out. */
export function InboundSmsForm() {
  const queryClient = useQueryClient()
  const [from, setFrom] = useState('0000000099')
  const [body, setBody] = useState('')
  const receive = useMutation({
    mutationFn: dispatcherApi.receiveSms,
    onSuccess: () => {
      setBody('')
      return queryClient.invalidateQueries({ queryKey: ['sms'] })
    },
  })

  function submit(event: FormEvent) {
    event.preventDefault()
    receive.mutate({ from, body })
  }

  return (
    <Panel
      title="Receive a text message"
      aside={<MockLabel>nothing arrives here by itself</MockLabel>}
    >
      <form onSubmit={submit} className="space-y-4">
        <p className="text-sm text-slate-300">
          Paste the message a phone page offers when it cannot send an answer. The incident is updated
          as if the message had come in through a real SMS service.
        </p>
        <ErrorAlert message={receive.isError ? getErrorMessage(receive.error) : ''} />
        <Field label="From (made-up numbers only)">
          <PhoneInput value={from} onChange={setFrom} />
        </Field>
        <Field label="Message">
          <textarea
            required
            rows={3}
            maxLength={1000}
            spellCheck={false}
            placeholder="MTA1 <token> <latitude>,<longitude> R=Y B=N H=? T=N"
            value={body}
            onChange={(e) => setBody(e.target.value)}
            className={`${inputClass} font-mono`}
          />
        </Field>
        <Button
          type="submit"
          look="primary"
          disabled={receive.isPending || from.length !== 10 || !body.trim()}
        >
          Read this message
        </Button>
        {receive.isSuccess && <Understood result={receive.data} />}
      </form>
    </Panel>
  )
}

function Understood({ result: { party, location, answers } }: { result: InboundSmsResult }) {
  return (
    <div role="status" className="rounded-md border border-slate-600 p-3 text-sm">
      <h3 className="font-semibold">Understood</h3>
      <dl className="mt-1 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1">
        <dt className="text-slate-400">From</dt>
        <dd>{PARTY_LABEL[party]}</dd>
        <dt className="text-slate-400">Location</dt>
        <dd>
          {location ? formatPlace(location) : 'Not in the message'}
          {location && party === 'VOLUNTEER' && ' (not used: a volunteer cannot change the location)'}
        </dd>
        {answers.map(({ question, value }) => (
          <div key={question} className="contents">
            <dt className="text-slate-400">{QUESTION_LABEL[question]}</dt>
            <dd>{ANSWER_LABEL[value]}</dd>
          </div>
        ))}
      </dl>
      {answers.length === 0 && <p className="mt-1">No answers in the message.</p>}
    </div>
  )
}
