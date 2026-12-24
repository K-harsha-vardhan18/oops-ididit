import { useMutation, useQueryClient } from '@tanstack/react-query'
import { usePolledQuery } from './usePolledQuery'

/**
 * State of a page opened from a link (reporter, volunteer or ambulance). Every action returns the
 * new view, which is shown at once instead of waiting for the next poll.
 */
export function useLinkView<T extends { serverTime: string }>(
  party: 'reporter' | 'volunteer' | 'ambulance',
  token: string,
  load: (token: string) => Promise<T>,
) {
  const queryClient = useQueryClient()
  const queryKey = [party, token]
  const query = usePolledQuery(queryKey, () => load(token))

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
  const clockOffset = query.data ? Date.parse(query.data.serverTime) - query.dataUpdatedAt : 0

  return { ...query, view: query.data, send, action, clockOffset }
}
