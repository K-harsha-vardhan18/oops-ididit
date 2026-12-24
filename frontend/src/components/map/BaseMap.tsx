import { useEffect, type ReactNode } from 'react'
import { MapContainer, Marker, Polyline, TileLayer, Tooltip, useMap } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'
import { useRoadMap } from '../../hooks/useRoadMap'
import type { GeoPoint } from '../../types/incident'
import { toLatLng } from './latLng'
import { markerIcon } from './markerIcon'
import { RoadLayer } from './RoadLayer'

export interface MapPlace {
  location: GeoPoint
  /** Always shown next to the marker, so its meaning does not depend on colour. */
  label: string
}

export interface MapRoute {
  points: GeoPoint[]
  color: string
  dashed?: boolean
}

interface BaseMapProps {
  label: string
  places?: MapPlace[]
  routes?: MapRoute[]
  className?: string
  children?: ReactNode
}

/** Moves the map only when the places change, so polling never undoes the user's own zoom. */
function FitTo({ points }: { points: GeoPoint[] }) {
  const map = useMap()
  const key = JSON.stringify(points.map(toLatLng))
  useEffect(() => {
    const positions = JSON.parse(key) as [number, number][]
    if (positions.length === 1) map.setView(positions[0], Math.max(map.getZoom(), 14), { animate: false })
    if (positions.length > 1) {
      map.fitBounds(positions, { padding: [44, 44], maxZoom: 15, animate: false })
    }
  }, [map, key])
  return null
}

export function BaseMap({
  label,
  places = [],
  routes = [],
  className = 'h-72',
  children,
}: BaseMapProps) {
  const roadMap = useRoadMap()
  const shown = [...places.map((p) => p.location), ...routes.flatMap((r) => r.points)]
  const area = roadMap ? [roadMap.southWest, roadMap.northEast] : []

  return (
    <div role="region" aria-label={label} className={`isolate overflow-hidden ${className}`}>
      <MapContainer
        center={[21.0, 84.44]}
        zoom={11}
        className="h-full w-full"
        scrollWheelZoom={false}
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
          maxZoom={19}
        />
        <RoadLayer />
        {routes.map((route, i) => (
          <Polyline
            key={`${i}-${route.color}-${route.dashed ?? false}`}
            positions={route.points.map(toLatLng)}
            pathOptions={{
              color: route.color,
              weight: 6,
              opacity: 0.9,
              dashArray: route.dashed ? '10 10' : undefined,
            }}
            interactive={false}
          />
        ))}
        {places.map((place) => (
          <Marker
            key={place.label}
            position={toLatLng(place.location)}
            icon={markerIcon}
            title={place.label}
            alt={place.label}
          >
            <Tooltip permanent direction="top">
              <span className="font-semibold">{place.label}</span>
            </Tooltip>
          </Marker>
        ))}
        <FitTo points={shown.length ? shown : area} />
        {children}
      </MapContainer>
    </div>
  )
}
