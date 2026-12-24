import { useEffect } from 'react'
import { forgetLink, saveLink, type UnsentAnswers } from '../utils/savedLink'
import type { PendingAnswers } from './useAnswerSender'

interface Options<T> {
  token: string
  link: { view: T | undefined; notFound: boolean; lastContact: number; clockOffset: number }
  pending: PendingAnswers
  /** Nothing may be kept once the incident or offer is closed. */
  closed: boolean
}

/** Keeps on the device what the page needs to open again without a network. See utils/savedLink.ts. */
export function useKeepLink<T>({ token, link, pending, closed }: Options<T>) {
  const { view, notFound, lastContact, clockOffset } = link
  useEffect(() => {
    if (closed || notFound) {
      forgetLink(token)
    } else if (view) {
      const unsent: UnsentAnswers = {}
      for (const [question, entry] of Object.entries(pending)) {
        // An answer the server refused would be refused again.
        if (entry && (entry.canRetry || entry.state === 'SENDING')) {
          unsent[question as keyof UnsentAnswers] = { value: entry.value, answeredAt: entry.answeredAt }
        }
      }
      saveLink({ token, savedAt: lastContact, clockOffset, view, unsent })
    }
  }, [token, view, notFound, lastContact, clockOffset, pending, closed])
}
