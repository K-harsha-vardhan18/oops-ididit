import { apiClient, PIN_HEADER } from './client'
import type {
  GeoPoint,
  IncidentDetail,
  IncidentSummary,
  InstructionRequest,
  OptionsView,
  RaiseIncidentRequest,
  SmsView,
} from '../types/incident'
import type { InboundSmsRequest, InboundSmsResult } from '../types/sms'

export interface SeenRequest {
  answerIds: number[]
  victimWorse: boolean
  /** Which "Victim is worse" report was on screen. A newer one stays unseen. */
  victimWorseAt?: string | null
}

const incident = (id: number, action = '') =>
  `/dispatcher/incidents/${id}${action}`

export const dispatcherApi = {
  /** Fails with 401 if the PIN is wrong. */
  checkPin: (pin: string) =>
    apiClient
      .get<void>('/dispatcher/session', { headers: { [PIN_HEADER]: pin } })
      .then(() => undefined),
  list: () =>
    apiClient
      .get<IncidentSummary[]>('/dispatcher/incidents')
      .then((r) => r.data),
  create: (data: RaiseIncidentRequest) =>
    apiClient
      .post<IncidentDetail>('/dispatcher/incidents', data)
      .then((r) => r.data),
  get: (id: number) =>
    apiClient.get<IncidentDetail>(incident(id)).then((r) => r.data),
  setLocation: (id: number, location: GeoPoint) =>
    apiClient
      .put<IncidentDetail>(incident(id, '/location'), location)
      .then((r) => r.data),
  seen: (id: number, data: SeenRequest) =>
    apiClient
      .post<IncidentDetail>(incident(id, '/seen'), data)
      .then((r) => r.data),
  options: (id: number) =>
    apiClient.get<OptionsView>(incident(id, '/options')).then((r) => r.data),
  instruct: (id: number, data: InstructionRequest) =>
    apiClient
      .post<IncidentDetail>(incident(id, '/instructions'), data)
      .then((r) => r.data),
  cancel: (id: number, reason?: string) =>
    apiClient
      .post<IncidentDetail>(incident(id, '/cancel'), { reason })
      .then((r) => r.data),
  complete: (id: number) =>
    apiClient
      .post<IncidentDetail>(incident(id, '/complete'))
      .then((r) => r.data),
  sms: () => apiClient.get<SmsView[]>('/dispatcher/sms').then((r) => r.data),
  /** MOCK: hands a simulated incoming message to the server. */
  receiveSms: (data: InboundSmsRequest) =>
    apiClient.post<InboundSmsResult>('/mock/sms/inbound', data).then((r) => r.data),
}
