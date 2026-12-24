import { useQuery, type QueryKey } from '@tanstack/react-query'
import { getErrorStatus, isUnreachable } from '../api/client'

export const POLL_MS = 2000

/**
 * Asks again every 2 seconds, also in a background window. The last known data stays available
 * when the server cannot be reached.
 */
export function usePolledQuery<T>(queryKey: QueryKey, queryFn: () => Promise<T>, enabled = true) {
  const query = useQuery({
    queryKey,
    queryFn,
    enabled,
    refetchInterval: ({ state }) => (getErrorStatus(state.error) === 404 ? false : POLL_MS),
    refetchIntervalInBackground: true,
    networkMode: 'always',
    retry: false,
    staleTime: 0,
  })
  // While the first answer is still missing, each new try clears the error. Remember that one failed.
  const failedBefore = query.data === undefined && query.errorUpdateCount > 0
  const unreachable = query.isError ? isUnreachable(query.error) : failedBefore
  return { ...query, unreachable, notFound: getErrorStatus(query.error) === 404 }
}
