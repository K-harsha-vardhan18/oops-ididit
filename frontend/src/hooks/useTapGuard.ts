import { useEffect, useRef } from 'react'

const GUARD_MS = 400

/**
 * Tells whether a tap came right after the screen changed. Such a tap was probably meant for what
 * was there before, for example the second half of a double tap on the previous question.
 */
export function useTapGuard(screen: string | number): () => boolean {
  const changedAt = useRef(0)
  useEffect(() => {
    changedAt.current = performance.now()
  }, [screen])
  return () => performance.now() - changedAt.current < GUARD_MS
}
