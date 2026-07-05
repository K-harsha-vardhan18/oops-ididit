import { apiClient } from './client'
import type { Hub, HubRequest } from '../types'

export const hubsApi = {
  list: () => apiClient.get<Hub[]>('/hubs').then((r) => r.data),
  get: (id: number) => apiClient.get<Hub>(`/hubs/${id}`).then((r) => r.data),
  create: (data: HubRequest) =>
    apiClient.post<Hub>('/hubs', data).then((r) => r.data),
  update: (id: number, data: HubRequest) =>
    apiClient.put<Hub>(`/hubs/${id}`, data).then((r) => r.data),
  delete: (id: number) => apiClient.delete(`/hubs/${id}`),
}
