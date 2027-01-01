import axios from 'axios'
import type { ApiError } from '../types'
import { clearPin, getPin } from '../utils/dispatcherPin'

// Same address as the page, so links also work through a phone tunnel.
// In development, Vite passes /api on to the backend (vite.config.ts).
const baseURL = '/api'

export const PIN_HEADER = 'X-Dispatcher-Pin'

/** True when the app answers from made-up data (src/api/mock) instead of the server. */
export const USE_MOCK_API = import.meta.env.VITE_USE_MOCK_API === 'true'

// Only these paths need the PIN. It is never sent with the public link pages.
const PIN_PATHS = /^\/(dispatcher|requests|assignments|volunteers|hubs|mock)(\/|$)/

export const apiClient = axios.create({
  baseURL,
  timeout: 8000,
  headers: { 'Content-Type': 'application/json' },
})

if (import.meta.env.VITE_USE_MOCK_API === 'true') {
  // Loaded only here, so the mock is not part of the normal bundle.
  apiClient.defaults.adapter = async (config) => {
    const { mockAdapter } = await import('./mock/adapter')
    return mockAdapter(config)
  }
}

apiClient.interceptors.request.use((config) => {
  const pin = getPin()
  if (pin && PIN_PATHS.test(config.url ?? '') && !config.headers.has(PIN_HEADER)) {
    config.headers.set(PIN_HEADER, pin)
  }
  return config
})

apiClient.interceptors.response.use(undefined, (error: unknown) => {
  // The PIN has changed or is wrong: ask for it again.
  if (getErrorStatus(error) === 401) clearPin()
  return Promise.reject(error)
})

export function getErrorStatus(error: unknown): number | null {
  return axios.isAxiosError(error) ? (error.response?.status ?? null) : null
}

/** The short reason from docs/INTERFACES.md section 7, for example OFFER_EXPIRED. */
export function getErrorCode(error: unknown): string | null {
  return axios.isAxiosError<ApiError>(error)
    ? (error.response?.data?.code ?? null)
    : null
}

/** The server itself says that this does not exist. A tunnel that is down may also answer 404. */
export function isNotFound(error: unknown): boolean {
  return (
    axios.isAxiosError<ApiError>(error) &&
    error.response?.status === 404 &&
    error.response.data?.status === 404
  )
}

/** No answer from the server, or only from something in front of it. */
export function isUnreachable(error: unknown): boolean {
  if (!axios.isAxiosError(error)) return false
  const status = error.response?.status
  return status === undefined || status >= 500 || (status === 404 && !isNotFound(error))
}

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
