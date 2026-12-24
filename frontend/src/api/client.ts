import axios from 'axios'
import type { ApiError } from '../types'

// Same address as the page, so links also work through a phone tunnel.
// In development, Vite passes /api on to the backend (vite.config.ts).
const baseURL = '/api'

export const apiClient = axios.create({
  baseURL,
  headers: { 'Content-Type': 'application/json' },
})

export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiError>(error)) {
    const data = error.response?.data
    if (data?.violations?.length) {
      return data.violations.map((v) => `${v.field}: ${v.message}`).join(', ')
    }
    if (data?.message) return data.message
    if (error.message) return error.message
  }
  if (error instanceof Error) return error.message
  return 'Something went wrong'
}
