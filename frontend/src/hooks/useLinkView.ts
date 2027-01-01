import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { readSavedLink } from '../utils/savedLink'
import type { NoticeView } from '../types/incident'
import { usePolledQuery } from './usePolledQuery'

/**
 * State of a page opened from a link (reporter, volunteer or ambulance). Every action returns the
 * new view, which is shown at once instead of waiting for the next poll. After a reload without a
 * network, it is the last view kept on the device (see useKeepLink).
 */
export function useLinkView<T extends { serverTime: string; notice: NoticeView | null }>(
  party: 'reporter' | 'volunteer' | 'ambulance',
  token: string,
  load: (token: string) => Promise<T>,
) {
  const queryClient = useQueryClient()
  const queryKey = [party, token]
  const query = usePolledQuery(queryKey, () => load(token))
  const [saved] = useState(() => readSavedLink<T>(token))

  /** Runs a request and shows the view it returns. Throws if it fails. */
  async function send(request: () => Promise<T>): Promise<void> {
    const view = await request()
    // An older poll that is still on its way must not replace this newer view.
    await queryClient.cancelQueries({ queryKey })
    queryClient.setQueryData(queryKey, view)
  }

  const action = useMutation({
    mutationFn: send,
    networkMode: 'always',
    onError: () => queryClient.invalidateQueries({ queryKey }),
  })

  // The device clock may be wrong, so times are compared with the server's clock.
  const clockOffset = query.data
    ? Date.parse(query.data.serverTime) - query.dataUpdatedAt
    : (saved?.clockOffset ?? 0)
  // Only once the server could not be reached, so that old news never passes for current news.
  const lastView = query.data ?? (query.unreachable ? saved?.view : undefined)
  // If the link no longer works, no news will ever come, so an old instruction must not stay on screen.
  const view = query.notFound ? undefined : lastView
  const wasMeet = (query.data ?? saved?.view)?.notice?.instruction === 'MEET'
  const lastContact = query.dataUpdatedAt || (saved?.savedAt ?? 0)

  return { ...query, view, wasMeet, send, action, clockOffset, lastContact, unsent: saved?.unsent }
}
