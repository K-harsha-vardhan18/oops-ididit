import { Polyline } from 'react-leaflet'
import { useRoadMap } from '../../hooks/useRoadMap'
import { toLatLng } from './latLng'

const MAIN_ROADS = /^(motorway|trunk|primary)/

/** Roads from our own server, so the map is useful without the internet. */
export function RoadLayer() {
  const map = useRoadMap()
  if (!map) return null
  return map.roads.map((road, i) => {
    const main = MAIN_ROADS.test(road.roadClass)
    return (
      <Polyline
        key={i}
        positions={road.points.map(toLatLng)}
        pathOptions={{
          color: main ? '#475569' : '#94a3b8',
          weight: main ? 5 : 2.5,
          opacity: 0.8,
        }}
        attribution={map.attribution}
        interactive={false}
      />
    )
  })
}
