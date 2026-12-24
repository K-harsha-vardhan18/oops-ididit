import type { GeoPoint } from '../../types/incident'

export const toLatLng = (point: GeoPoint): [number, number] => [
  point.latitude,
  point.longitude,
]
