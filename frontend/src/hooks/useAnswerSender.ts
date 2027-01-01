import { useEffect, useRef, useState } from 'react'
import { isUnreachable } from '../api/client'
import type { AnswerRequest } from '../api/links'
import type { AnswerValue, QuestionKey } from '../types/incident'
import type { UnsentAnswers } from '../utils/savedLink'

export interface PendingAnswer {
  value: AnswerValue
  answeredAt: string
  state: 'SENDING' | 'FAILED'
  /** True if the server could not be reached, so trying again makes sense. */
  canRetry: boolean
  tap: number
}

export type PendingAnswers = Partial<Record<QuestionKey, PendingAnswer>>

interface Options {
  send: (answer: AnswerRequest) => Promise<void>
  clockOffset: number
  /** Changes after every successful poll: a sign that the connection works. */
  connectedAt: number
  /** Answers from before a reload that were not sent. */
  unsent?: UnsentAnswers
}

function restore(unsent: UnsentAnswers = {}): PendingAnswers {
  const pending: PendingAnswers = {}
  for (const [question, answer] of Object.entries(unsent)) {
    pending[question as QuestionKey] = { ...answer, state: 'FAILED', canRetry: true, tap: 0 }
  }
  return pending
}

/** Sends each answer as soon as it is tapped, in order, and keeps the ones that failed. */
export function useAnswerSender({ send, clockOffset, connectedAt, unsent }: Options) {
  const [pending, setPending] = useState<PendingAnswers>(() => restore(unsent))
  const queue = useRef<Promise<void>>(Promise.resolve())
  const lastTap = useRef(0)

  function deliver(question: QuestionKey, value: AnswerValue, answeredAt: string) {
    const tap = ++lastTap.current
    // Changes the state of this tap only, never of a newer one for the same question.
    const settle = (next: PendingAnswer | undefined) =>
      setPending((all) => (all[question]?.tap === tap ? { ...all, [question]: next } : all))

    const entry: PendingAnswer = { value, answeredAt, state: 'SENDING', canRetry: false, tap }
    setPending((all) => ({ ...all, [question]: entry }))
    queue.current = queue.current.then(async () => {
      try {
        await send({ question, value, answeredAt })
        settle(undefined)
      } catch (error) {
        settle({ ...entry, state: 'FAILED', canRetry: isUnreachable(error) })
      }
    })
  }

  function answer(question: QuestionKey, value: AnswerValue) {
    deliver(question, value, new Date(Date.now() + clockOffset).toISOString())
  }

  function retry(question: QuestionKey) {
    const failed = pending[question]
    if (failed?.state === 'FAILED') deliver(question, failed.value, failed.answeredAt)
  }

  const retryAll = useRef(() => {})
  useEffect(() => {
    retryAll.current = () => {
      for (const [question, entry] of Object.entries(pending)) {
        if (entry?.canRetry) retry(question as QuestionKey)
      }
    }
  })
  useEffect(() => {
    if (connectedAt) retryAll.current()
  }, [connectedAt])

  return { pending, answer, retry }
}
