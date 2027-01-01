// MOCK server that runs in the browser. Switched on with VITE_USE_MOCK_API=true.
// It answers the same requests as the real API, so pages do not know the difference.
import {
  AxiosError,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import type { ApiError, Hub, HubRequest, Volunteer, VolunteerUpdateRequest } from '../../types'
import * as dispatch from './dispatch'
import { linkNotFound, MockError } from './errors'
import { MOCK_MAP } from './map'
import { isMockOffline, loadState, saveState, type MockIncident, type MockState } from './state'
import { ambulanceView, detailView, reporterView, summaryView, volunteerView } from './views'

export const MOCK_PIN = '1234'
const DELAY_MS = 150

type Body = any
type Result = { status?: number; data?: unknown }
type Handler = (state: MockState, part: string, body: Body) => Result

interface Endpoint {
  method: string
  pattern: RegExp
  handle: Handler
}

const endpoint = (method: string, pattern: RegExp, handle: Handler): Endpoint => ({
  method,
  pattern,
  handle,
})

// ---- Who the link or number belongs to ----

const reporter =
  (action: (state: MockState, incident: MockIncident, body: Body) => void): Handler =>
  (state, token, body) => {
    const incident = state.incidents.find((i) => i.reporterToken === token)
    if (!incident) throw linkNotFound()
    action(state, incident, body)
    return { data: reporterView(state, incident) }
  }

const ambulance =
  (action: (state: MockState, incident: MockIncident, body: Body) => void): Handler =>
  (state, token, body) => {
    const incident = state.incidents.find((i) => i.ambulanceToken === token)
    if (!incident) throw linkNotFound()
    action(state, incident, body)
    return { data: ambulanceView(state, incident) }
  }

const volunteer =
  (
    action: (
      state: MockState,
      incident: MockIncident,
      offer: MockState['offers'][number],
      body: Body,
    ) => void,
  ): Handler =>
  (state, token, body) => {
    const offer = state.offers.find((o) => o.token === token)
    if (!offer) throw linkNotFound()
    const incident = state.incidents.find((i) => i.id === offer.incidentId)!
    action(state, incident, offer, body)
    return { data: volunteerView(state, incident, offer) }
  }

function findById<T extends { id: number }>(items: T[], id: string): T {
  const item = items.find((i) => i.id === Number(id))
  if (!item) throw new MockError(404, null, 'Not found')
  return item
}

const forDispatcher =
  (action: (state: MockState, incident: MockIncident, body: Body) => void): Handler =>
  (state, id, body) => {
    const incident = findById(state.incidents, id)
    action(state, incident, body)
    return { data: detailView(state, incident) }
  }

const nothing = () => undefined

// ---- Admin pages ----

function volunteerFrom(state: MockState, id: number, body: VolunteerUpdateRequest): Volunteer {
  return {
    id,
    name: body.name,
    phoneNumber: body.phoneNumber,
    status: body.status ?? 'AVAILABLE',
    specialities: body.specialities,
    hubId: body.hubId,
    hubName: findById(state.hubs, String(body.hubId)).name,
    latitude: body.latitude ?? null,
    longitude: body.longitude ?? null,
    tier: body.tier ?? 'HELPER',
    language: body.language ?? 'EN',
    verified: body.verified ?? false,
    phoneChecked: body.phoneChecked ?? false,
    certificateChecked: body.certificateChecked ?? false,
    licenceChecked: body.licenceChecked ?? false,
    vehicleChecked: body.vehicleChecked ?? false,
  }
}

function saveVolunteer(state: MockState, saved: Volunteer): Result {
  state.volunteers = [...state.volunteers.filter((v) => v.id !== saved.id), saved].toSorted(
    (a, b) => a.id - b.id,
  )
  dispatch.searchForAll(state, saved.id)
  return { data: saved }
}

function saveHub(state: MockState, id: number, body: HubRequest): Result {
  const saved: Hub = { id, ...body }
  state.hubs = [...state.hubs.filter((h) => h.id !== id), saved].toSorted((a, b) => a.id - b.id)
  return { data: saved }
}

// ---- All endpoints ----

const ENDPOINTS: Endpoint[] = [
  endpoint('get', /^\/public\/map$/, () => ({ data: MOCK_MAP })),
  endpoint('post', /^\/public\/incidents$/, (state, _, body) => {
    const token = dispatch.raiseIncident(state, body, 'WEB').reporterToken
    return { status: 201, data: { token, path: `/r/${token}` } }
  }),

  endpoint('get', /^\/reporter\/([^/]+)$/, reporter(nothing)),
  endpoint('put', /^\/reporter\/([^/]+)\/location$/, reporter(dispatch.setLocation)),
  endpoint(
    'put',
    /^\/reporter\/([^/]+)\/language$/,
    reporter((_, incident, body) => dispatch.setLanguage(incident, body.language)),
  ),
  endpoint(
    'post',
    /^\/reporter\/([^/]+)\/answers$/,
    reporter((state, incident, body) => dispatch.addAnswer(state, incident, null, body)),
  ),
  endpoint(
    'post',
    /^\/reporter\/([^/]+)\/acks$/,
    reporter((state, incident, body) =>
      dispatch.acknowledge(state, incident, 'REPORTER', body.noticeId),
    ),
  ),
  endpoint('post', /^\/reporter\/([^/]+)\/help$/, (state, token, body) => {
    reporter((_, incident) => dispatch.offerHelp(state, incident, body.phoneNumber))(state, token, body)
    return { status: 202 }
  }),

  endpoint('get', /^\/volunteer\/([^/]+)$/, volunteer(nothing)),
  endpoint('post', /^\/volunteer\/([^/]+)\/accept$/, volunteer(dispatch.accept)),
  endpoint('post', /^\/volunteer\/([^/]+)\/reject$/, volunteer(dispatch.reject)),
  endpoint(
    'post',
    /^\/volunteer\/([^/]+)\/arrived$/,
    volunteer((_state, _incident, offer) => dispatch.arrive(offer)),
  ),
  endpoint(
    'post',
    /^\/volunteer\/([^/]+)\/answers$/,
    volunteer((state, incident, offer, body) => {
      if (offer.status !== 'ACCEPTED') throw new MockError(409, 'OFFER_CLOSED', 'Not accepted')
      dispatch.addAnswer(state, incident, offer, body)
    }),
  ),
  endpoint(
    'post',
    /^\/volunteer\/([^/]+)\/worse$/,
    volunteer((_state, incident, offer) => dispatch.reportWorse(incident, offer)),
  ),
  endpoint(
    'post',
    /^\/volunteer\/([^/]+)\/acks$/,
    volunteer((state, incident, offer, body) =>
      dispatch.acknowledge(state, incident, dispatch.ackKey('VOLUNTEER', offer), body.noticeId),
    ),
  ),
  endpoint('post', /^\/volunteer\/([^/]+)\/cancel$/, volunteer(dispatch.volunteerCancels)),
  endpoint('post', /^\/volunteer\/([^/]+)\/complete$/, volunteer(dispatch.volunteerCompletes)),

  endpoint('get', /^\/ambulance\/([^/]+)$/, ambulance(nothing)),
  endpoint(
    'post',
    /^\/ambulance\/([^/]+)\/acks$/,
    ambulance((state, incident, body) =>
      dispatch.acknowledge(state, incident, 'AMBULANCE', body.noticeId),
    ),
  ),

  endpoint('get', /^\/dispatcher\/session$/, () => ({ status: 204 })),
  endpoint('get', /^\/dispatcher\/incidents$/, (state) => ({
    data: state.incidents.map((i) => summaryView(state, i)).toReversed(),
  })),
  endpoint('post', /^\/dispatcher\/incidents$/, (state, _, body) => ({
    status: 201,
    data: detailView(state, dispatch.raiseIncident(state, body, 'DISPATCHER')),
  })),
  endpoint('get', /^\/dispatcher\/incidents\/(\d+)$/, forDispatcher(nothing)),
  endpoint('put', /^\/dispatcher\/incidents\/(\d+)\/location$/, forDispatcher(dispatch.setLocation)),
  endpoint('post', /^\/dispatcher\/incidents\/(\d+)\/seen$/, forDispatcher(dispatch.markSeen)),
  endpoint('get', /^\/dispatcher\/incidents\/(\d+)\/options$/, (state, id) => ({
    data: dispatch.options(state, findById(state.incidents, id)),
  })),
  endpoint('post', /^\/dispatcher\/incidents\/(\d+)\/instructions$/, forDispatcher(dispatch.instruct)),
  endpoint(
    'post',
    /^\/dispatcher\/incidents\/(\d+)\/cancel$/,
    forDispatcher((state, incident, body) =>
      dispatch.closeIncident(state, incident, 'CANCELLED', body?.reason ?? null),
    ),
  ),
  endpoint(
    'post',
    /^\/dispatcher\/incidents\/(\d+)\/complete$/,
    forDispatcher((state, incident) => dispatch.closeIncident(state, incident, 'COMPLETED')),
  ),
  endpoint('get', /^\/dispatcher\/sms$/, (state) => ({ data: state.sms.toReversed() })),

  endpoint('get', /^\/volunteers$/, (state) => ({ data: state.volunteers })),
  endpoint('post', /^\/volunteers$/, (state, _, body) =>
    saveVolunteer(state, volunteerFrom(state, state.nextId++, body)),
  ),
  endpoint('put', /^\/volunteers\/(\d+)$/, (state, id, body) =>
    saveVolunteer(state, volunteerFrom(state, Number(id), body)),
  ),
  endpoint('delete', /^\/volunteers\/(\d+)$/, (state, id) => {
    if (state.offers.some((o) => o.volunteerId === Number(id))) {
      throw new MockError(409, null, 'This volunteer has offers and cannot be deleted')
    }
    state.volunteers = state.volunteers.filter((v) => v.id !== Number(id))
    return { status: 204 }
  }),
  endpoint('get', /^\/hubs$/, (state) => ({ data: state.hubs })),
  endpoint('post', /^\/hubs$/, (state, _, body) => saveHub(state, state.nextId++, body)),
  endpoint('put', /^\/hubs\/(\d+)$/, (state, id, body) => saveHub(state, Number(id), body)),
  endpoint('delete', /^\/hubs\/(\d+)$/, (state, id) => {
    state.hubs = state.hubs.filter((h) => h.id !== Number(id))
    return { status: 204 }
  }),
  // The pages from before the hackathon only need these to open.
  endpoint('get', /^\/(?:requests|assignments)$/, () => ({ data: [] })),
]

const NEEDS_PIN = /^\/(dispatcher|requests|assignments|volunteers|hubs)(\/|$)/

function answer(config: InternalAxiosRequestConfig): Result {
  const url = config.url ?? ''
  if (NEEDS_PIN.test(url) && config.headers.get('X-Dispatcher-Pin') !== MOCK_PIN) {
    throw new MockError(401, 'PIN_REQUIRED', 'The PIN is missing or wrong')
  }
  for (const { method, pattern, handle } of ENDPOINTS) {
    const match = method === config.method ? pattern.exec(url) : null
    if (!match) continue
    const body = config.data ? JSON.parse(config.data as string) : undefined
    const state = loadState()
    dispatch.checkOffers(state)
    const result = handle(state, decodeURIComponent(match[1] ?? ''), body)
    saveState(state)
    return result
  }
  throw new MockError(501, 'NOT_IMPLEMENTED', `The mock has no answer for ${config.method} ${url}`)
}

/** One request at a time over all windows, so they never overwrite each other. */
function oneAtATime<T>(work: () => T): Promise<T> {
  return navigator.locks
    ? (navigator.locks.request('mock_api', work) as Promise<T>)
    : Promise.resolve().then(work)
}

export async function mockAdapter(config: InternalAxiosRequestConfig): Promise<AxiosResponse> {
  await new Promise((resolve) => setTimeout(resolve, DELAY_MS))
  if (isMockOffline()) {
    throw new AxiosError('Network Error (mock)', AxiosError.ERR_NETWORK, config)
  }
  try {
    const { status = 200, data } = await oneAtATime(() => answer(config))
    return respond(config, status, data === undefined ? '' : structuredClone(data))
  } catch (error) {
    if (!(error instanceof MockError)) throw error
    const body: ApiError = {
      timestamp: new Date().toISOString(),
      status: error.status,
      error: 'Mock error',
      message: error.message,
      path: config.url ?? '',
      code: error.code,
    }
    throw new AxiosError(
      error.message,
      AxiosError.ERR_BAD_RESPONSE,
      config,
      null,
      respond(config, error.status, body),
    )
  }
}

function respond(config: InternalAxiosRequestConfig, status: number, data: unknown): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config }
}
