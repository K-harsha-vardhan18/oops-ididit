// The pages people open from a link. The token in the path is the only key.
import { apiClient } from './client'
import type {
  AmbulanceView,
  AnswerValue,
  GeoPoint,
  Language,
  QuestionKey,
  ReporterView,
  VolunteerView,
} from '../types/incident'

export interface AnswerRequest {
  question: QuestionKey
  value: AnswerValue
  /** When the person tapped, if the answer was sent later. */
  answeredAt?: string
}

const path = (party: string, token: string, action = '') =>
  `/${party}/${encodeURIComponent(token)}${action}`

export const reporterApi = {
  get: (token: string) =>
    apiClient.get<ReporterView>(path('reporter', token)).then((r) => r.data),
  setLocation: (token: string, location: GeoPoint) =>
    apiClient
      .put<ReporterView>(path('reporter', token, '/location'), location)
      .then((r) => r.data),
  setLanguage: (token: string, language: Language) =>
    apiClient
      .put<ReporterView>(path('reporter', token, '/language'), { language })
      .then((r) => r.data),
  answer: (token: string, answer: AnswerRequest) =>
    apiClient
      .post<ReporterView>(path('reporter', token, '/answers'), answer)
      .then((r) => r.data),
  acknowledge: (token: string, noticeId: number) =>
    apiClient
      .post<ReporterView>(path('reporter', token, '/acks'), { noticeId })
      .then((r) => r.data),
  offerHelp: (token: string, phoneNumber: string) =>
    apiClient
      .post<void>(path('reporter', token, '/help'), { phoneNumber })
      .then(() => undefined),
}

export type VolunteerAction = 'accept' | 'reject' | 'arrived' | 'worse' | 'complete'

export const volunteerLinkApi = {
  get: (token: string) =>
    apiClient.get<VolunteerView>(path('volunteer', token)).then((r) => r.data),
  act: (token: string, action: VolunteerAction) =>
    apiClient
      .post<VolunteerView>(path('volunteer', token, `/${action}`))
      .then((r) => r.data),
  answer: (token: string, answer: AnswerRequest) =>
    apiClient
      .post<VolunteerView>(path('volunteer', token, '/answers'), answer)
      .then((r) => r.data),
  acknowledge: (token: string, noticeId: number) =>
    apiClient
      .post<VolunteerView>(path('volunteer', token, '/acks'), { noticeId })
      .then((r) => r.data),
  cancel: (token: string, reason?: string) =>
    apiClient
      .post<VolunteerView>(path('volunteer', token, '/cancel'), { reason })
      .then((r) => r.data),
}

export const ambulanceApi = {
  get: (token: string) =>
    apiClient.get<AmbulanceView>(path('ambulance', token)).then((r) => r.data),
  acknowledge: (token: string, noticeId: number) =>
    apiClient
      .post<AmbulanceView>(path('ambulance', token, '/acks'), { noticeId })
      .then((r) => r.data),
}
