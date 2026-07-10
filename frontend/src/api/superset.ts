import { apiClient } from './client'

export const supersetApi = {
  getGuestToken: () =>
    apiClient
      .get<{ token: string }>('/admin/superset/guest-token')
      .then((r) => r.data.token),
}
