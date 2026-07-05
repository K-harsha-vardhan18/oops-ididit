import { apiClient } from './client'
import type { Assignment, AssignmentAcceptResponse } from '../types'

export const assignmentsApi = {
  list: () =>
    apiClient.get<Assignment[]>('/assignments').then((r) => r.data),
  get: (id: number) =>
    apiClient.get<Assignment>(`/assignments/${id}`).then((r) => r.data),
  accept: (id: number) =>
    apiClient
      .put<AssignmentAcceptResponse>(`/assignments/${id}/accept`)
      .then((r) => r.data),
  reject: (id: number) =>
    apiClient.put<Assignment>(`/assignments/${id}/reject`).then((r) => r.data),
  complete: (id: number) =>
    apiClient.put<Assignment>(`/assignments/${id}/complete`).then((r) => r.data),
}
