import { apiClient } from './client'
import type { IncidentLink, RaiseIncidentRequest, RoadMap } from '../types/incident'

export const publicApi = {
  raiseIncident: (data: RaiseIncidentRequest) =>
    apiClient.post<IncidentLink>('/public/incidents', data).then((r) => r.data),
  map: () => apiClient.get<RoadMap>('/public/map').then((r) => r.data),
}
