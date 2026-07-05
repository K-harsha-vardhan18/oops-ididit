import { apiClient } from './client'
import type { HelpRequest, HelpRequestCreate } from '../types'

export const requestsApi = {
  list: () => apiClient.get<HelpRequest[]>('/requests').then((r) => r.data),
  get: (id: number) =>
    apiClient.get<HelpRequest>(`/requests/${id}`).then((r) => r.data),
  create: (data: HelpRequestCreate) =>
    apiClient.post<HelpRequest>('/requests', data).then((r) => r.data),
  complete: (id: number) =>
    apiClient.put<HelpRequest>(`/requests/${id}/complete`).then((r) => r.data),
}
