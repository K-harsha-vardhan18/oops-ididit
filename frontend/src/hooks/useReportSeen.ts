import { useEffect, useRef, useState, type RefObject } from 'react'
import type { AnswerView } from '../types/incident'

/**
 * Tells the server which answers the dispatcher has really had on screen: the element with the
 * answers is in view and the browser tab is in front. The sender then sees "Dispatcher received".
 */
export function useReportSeen(
  element: RefObject<HTMLElement | null>,
  answers: AnswerView[],
  updatedAt: number,
  report: (answerIds: number[]) => void,
) {
  const [inView, setInView] = useState(false)
  const latestReport = useRef(report)
  useEffect(() => {
    latestReport.current = report
  })

  useEffect(() => {
    if (!element.current) return
    const observer = new IntersectionObserver(
      ([entry]) => setInView(entry.isIntersecting),
      { threshold: 0.6 },
    )
    observer.observe(element.current)
    return () => observer.disconnect()
  }, [element])

  // Checked after every poll, so a tab that comes to the front reports within 2 seconds.
  const unseen = answers.filter((a) => !a.seenByDispatcher).map((a) => a.id)
  const key = unseen.join(',')
  useEffect(() => {
    if (!inView || !key || document.visibilityState !== 'visible') return
    latestReport.current(key.split(',').map(Number))
  }, [inView, key, updatedAt])
}
