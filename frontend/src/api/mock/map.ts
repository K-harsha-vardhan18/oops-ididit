// MOCK map: a few made-up straight lines near 21.07, 84.34. These are not real roads.
import type { AmbulanceBase, GeoPoint, Hospital, RoadMap } from '../../types/incident'

const at = (latitude: number, longitude: number): GeoPoint => ({ latitude, longitude })

interface MockRoad {
  roadClass: 'trunk' | 'tertiary'
  ref: string | null
  corners: GeoPoint[]
}

const ROADS: MockRoad[] = [
  {
    roadClass: 'trunk',
    ref: 'Mock highway',
    corners: [
      at(21.12, 84.27),
      at(21.071, 84.341),
      at(21.04, 84.385),
      at(21.005, 84.435),
      at(20.97, 84.49),
      at(20.932, 84.546),
      at(20.89, 84.62),
    ],
  },
  { roadClass: 'tertiary', ref: null, corners: [at(21.04, 84.385), at(21.0, 84.36), at(20.965, 84.37)] },
  { roadClass: 'tertiary', ref: null, corners: [at(21.005, 84.435), at(21.03, 84.47), at(21.045, 84.52)] },
  { roadClass: 'tertiary', ref: null, corners: [at(20.97, 84.49), at(20.955, 84.46), at(20.92, 84.45)] },
  { roadClass: 'tertiary', ref: null, corners: [at(20.932, 84.546), at(20.9, 84.52), at(20.87, 84.525)] },
]

const POINTS_PER_SEGMENT = 5

function addPoints(corners: GeoPoint[]): GeoPoint[] {
  const points = [corners[0]]
  for (let i = 1; i < corners.length; i++) {
    const from = corners[i - 1]
    const to = corners[i]
    for (let step = 1; step <= POINTS_PER_SEGMENT; step++) {
      const part = step / POINTS_PER_SEGMENT
      points.push(
        at(
          Number((from.latitude + (to.latitude - from.latitude) * part).toFixed(5)),
          Number((from.longitude + (to.longitude - from.longitude) * part).toFixed(5)),
        ),
      )
    }
  }
  return points
}

const hospitals: Hospital[] = [
  { id: 'mock-hospital-1', name: 'Mock Hospital West', location: at(21.071, 84.341) },
]

const ambulanceBases: AmbulanceBase[] = [
  { id: 'mock-base-1', name: 'Mock Base West', location: at(21.071, 84.341) },
  { id: 'mock-base-2', name: 'Mock Base Far West', location: at(21.12, 84.27) },
]

export const MOCK_MAP: RoadMap = {
  southWest: at(20.86, 84.26),
  northEast: at(21.13, 84.63),
  roads: ROADS.map((road) => ({
    roadClass: road.roadClass,
    ref: road.ref,
    points: addPoints(road.corners),
  })),
  hospitals,
  ambulanceBases,
  attribution: 'MOCK roads: made-up lines, not real',
}
