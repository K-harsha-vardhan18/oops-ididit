import { useQuery } from '@tanstack/react-query'
import { publicApi } from '../api/public'

/** Roads for drawing. They never change, so one successful answer is enough. */
export function useRoadMap() {
  return useQuery({
    queryKey: ['road-map'],
    queryFn: publicApi.map,
    staleTime: Infinity,
    gcTime: Infinity,
    retry: false,
    networkMode: 'always',
    refetchInterval: ({ state }) => (state.data ? false : 5000),
  }).data
}
