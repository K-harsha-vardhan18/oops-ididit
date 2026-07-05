import { apiClient } from './client'
import type {
  Volunteer,
  VolunteerRequest,
  VolunteerUpdateRequest,
} from '../types'

export const volunteersApi = {
  list: () => apiClient.get<Volunteer[]>('/volunteers').then((r) => r.data),
  get: (id: number) =>
    apiClient.get<Volunteer>(`/volunteers/${id}`).then((r) => r.data),
  create: (data: VolunteerRequest) =>
    apiClient.post<Volunteer>('/volunteers', data).then((r) => r.data),
  update: (id: number, data: VolunteerUpdateRequest) =>
    apiClient.put<Volunteer>(`/volunteers/${id}`, data).then((r) => r.data),
  delete: (id: number) => apiClient.delete(`/volunteers/${id}`),
}
