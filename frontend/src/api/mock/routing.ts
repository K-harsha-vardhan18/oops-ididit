// MOCK routing over the made-up map. The real rules live in the Java RendezvousService.
import type {
  AmbulanceBase,
  CareOption,
  GeoPoint,
  NotSuggestedReason,
  RendezvousResult,
  Tier,
} from '../../types/incident'
import { MOCK_MAP } from './map'

const SPEED_KMH: Record<string, number> = { trunk: 50, tertiary: 30 }
const OFF_ROAD_KMH = 10
const TIMINGS = { dispatch: 3, response: 2, decision: 2, loading: 3, transfer: 3, minGain: 5 }

interface Edge {
  to: string
  minutes: number
}

interface Route {
  minutes: number
  points: GeoPoint[]
}

const nodeId = (point: GeoPoint) => `${point.latitude},${point.longitude}`

function kilometres(a: GeoPoint, b: GeoPoint): number {
  const north = (a.latitude - b.latitude) * 111.2
  const east =
    (a.longitude - b.longitude) * 111.2 * Math.cos((a.latitude * Math.PI) / 180)
  return Math.hypot(north, east)
}

const nodes = new Map<string, GeoPoint>()
const edges = new Map<string, Edge[]>()

for (const road of MOCK_MAP.roads) {
  road.points.forEach((point, i) => {
    nodes.set(nodeId(point), point)
    if (i === 0) return
    const previous = road.points[i - 1]
    const minutes = (kilometres(previous, point) / SPEED_KMH[road.roadClass]) * 60
    connect(previous, point, minutes)
    connect(point, previous, minutes)
  })
}

function connect(from: GeoPoint, to: GeoPoint, minutes: number) {
  const list = edges.get(nodeId(from)) ?? []
  list.push({ to: nodeId(to), minutes })
  edges.set(nodeId(from), list)
}

function nearestNode(point: GeoPoint): GeoPoint {
  let best = MOCK_MAP.roads[0].points[0]
  for (const node of nodes.values()) {
    if (kilometres(node, point) < kilometres(best, point)) best = node
  }
  return best
}

/** Shortest path (Dijkstra). The graph is small, so a plain scan is fast enough. */
export function route(from: GeoPoint, to: GeoPoint): Route {
  const start = nearestNode(from)
  const end = nearestNode(to)
  const minutes = new Map([[nodeId(start), 0]])
  const previous = new Map<string, string>()
  const open = new Set([nodeId(start)])
  while (open.size) {
    const current = [...open].reduce((a, b) => (minutes.get(a)! <= minutes.get(b)! ? a : b))
    if (current === nodeId(end)) break
    open.delete(current)
    for (const edge of edges.get(current) ?? []) {
      const total = minutes.get(current)! + edge.minutes
      if (total < (minutes.get(edge.to) ?? Infinity)) {
        minutes.set(edge.to, total)
        previous.set(edge.to, current)
        open.add(edge.to)
      }
    }
  }
  const points: GeoPoint[] = []
  for (let id: string | undefined = nodeId(end); id; id = previous.get(id)) {
    points.unshift(nodes.get(id)!)
  }
  const offRoad = kilometres(from, start) + kilometres(end, to)
  return {
    minutes: minutes.get(nodeId(end))! + (offRoad / OFF_ROAD_KMH) * 60,
    points: [from, ...points, to],
  }
}

export function nearestBase(crash: GeoPoint): AmbulanceBase {
  return MOCK_MAP.ambulanceBases.reduce((a, b) =>
    route(a.location, crash).minutes <= route(b.location, crash).minutes ? a : b,
  )
}

export const ambulanceArrival = (base: AmbulanceBase, crash: GeoPoint) =>
  TIMINGS.dispatch + route(base.location, crash).minutes

export const volunteerArrival = (from: GeoPoint, crash: GeoPoint) =>
  TIMINGS.response + route(from, crash).minutes

export function compare(
  crash: GeoPoint,
  base: AmbulanceBase,
  volunteer: { location: GeoPoint; tier: Tier } | null,
): RendezvousResult {
  const hospital = MOCK_MAP.hospitals[0]
  const ambulanceIn = route(base.location, crash)
  const ambulanceAt = TIMINGS.dispatch + ambulanceIn.minutes
  const volunteerIn = volunteer && route(volunteer.location, crash)
  const volunteerAt = volunteerIn ? TIMINGS.response + volunteerIn.minutes : Infinity
  const crashToHospital = route(crash, hospital.location)

  const waitOption: CareOption = {
    firstHelperMinutes: Math.min(ambulanceAt, volunteerAt),
    paramedicContactMinutes: ambulanceAt,
    hospitalMinutes: ambulanceAt + TIMINGS.loading + crashToHospital.minutes,
    hospital,
    meetingPoint: null,
    volunteerRoute: volunteerIn?.points ?? [],
    ambulanceRoute: ambulanceIn.points,
  }
  if (!volunteer) {
    return { waitOption, meet: null, direct: null, meetSuggested: false, reasons: ['NO_VOLUNTEER'] }
  }

  const ready = volunteerAt + TIMINGS.decision + TIMINGS.loading
  let meet: CareOption | null = null
  // The route starts and ends with the exact places; only the junctions between them count.
  for (const point of ambulanceIn.points.slice(1, -2)) {
    const byVolunteer = route(crash, point)
    const byAmbulance = route(base.location, point)
    const contact = Math.max(
      ready + byVolunteer.minutes,
      TIMINGS.dispatch + byAmbulance.minutes,
    )
    if (meet && meet.paramedicContactMinutes <= contact) continue
    meet = {
      firstHelperMinutes: Math.min(ambulanceAt, volunteerAt),
      paramedicContactMinutes: contact,
      hospitalMinutes: contact + TIMINGS.transfer + route(point, hospital.location).minutes,
      hospital,
      meetingPoint: {
        nodeId: nodeId(point),
        location: point,
        label: `Mock junction ${point.latitude.toFixed(3)}, ${point.longitude.toFixed(3)}`,
      },
      volunteerRoute: byVolunteer.points,
      ambulanceRoute: byAmbulance.points,
    }
  }
  const directArrival = ready + crashToHospital.minutes
  const direct: CareOption = {
    firstHelperMinutes: volunteerAt,
    paramedicContactMinutes: directArrival,
    hospitalMinutes: directArrival,
    hospital,
    meetingPoint: null,
    volunteerRoute: crashToHospital.points,
    ambulanceRoute: [],
  }

  const reasons: NotSuggestedReason[] = []
  if (volunteer.tier !== 'TRANSPORTER') reasons.push('NOT_TRANSPORTER')
  if (volunteerAt >= ambulanceAt) reasons.push('VOLUNTEER_NOT_BEFORE_AMBULANCE')
  if (!meet) {
    reasons.push('NO_ROUTE')
  } else {
    if (ambulanceAt - meet.paramedicContactMinutes < TIMINGS.minGain) reasons.push('GAIN_TOO_SMALL')
    if (meet.hospitalMinutes > waitOption.hospitalMinutes) reasons.push('HOSPITAL_LATER')
  }
  return { waitOption, meet, direct, meetSuggested: reasons.length === 0, reasons }
}
