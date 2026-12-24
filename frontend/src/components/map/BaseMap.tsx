import { useEffect, type ReactNode } from 'react'
import { MapContainer, Marker, Pane, Polyline, TileLayer, Tooltip, useMap } from 'react-leaflet'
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

/** Places at the same spot share one marker, so that their labels do not cover each other. */
function mergePlaces(places: MapPlace[]): MapPlace[] {
  const merged = new Map<string, MapPlace>()
  for (const place of places) {
    const key = toLatLng(place.location).join()
    const same = merged.get(key)
    merged.set(key, same ? { ...same, label: `${same.label}, ${place.label}` } : place)
  }
  return [...merged.values()]
}

const isSouthOf = (a: MapPlace, b: MapPlace) => a.location.latitude < b.location.latitude

/** Moves the map only when the places change, so polling never undoes the user's own zoom. */
function FitTo({ points, margin }: { points: GeoPoint[]; margin: number }) {
  const map = useMap()
  const key = JSON.stringify(points.map(toLatLng))
  useEffect(() => {
    const positions = JSON.parse(key) as [number, number][]
    if (positions.length === 1) map.setView(positions[0], Math.max(map.getZoom(), 14), { animate: false })
    if (positions.length > 1) {
      map.fitBounds(positions, { padding: [margin, margin], maxZoom: 15, animate: false })
    }
  }, [map, key, margin])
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
  const markers = mergePlaces(places)
  // The southernmost label goes below its marker, so that labels of near places stay readable.
  const lowest = markers.length > 1 && markers.reduce((a, b) => (isSouthOf(b, a) ? b : a))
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
        {/* Below the routes, whichever of them loads first. */}
        <Pane name="roads" style={{ zIndex: 350 }}>
          <RoadLayer />
        </Pane>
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
        {markers.map((place) => (
          <Marker
            key={place.label}
            position={toLatLng(place.location)}
            icon={markerIcon}
            title={place.label}
            alt={place.label}
          >
            <Tooltip
              key={String(place === lowest)}
              permanent
              direction={place === lowest ? 'bottom' : 'top'}
              offset={place === lowest ? [0, 38] : [0, 0]}
            >
              <span className="font-semibold">{place.label}</span>
            </Tooltip>
          </Marker>
        ))}
        {/* Room for the labels around places; none needed around the whole area. */}
        <FitTo points={shown.length ? shown : area} margin={shown.length ? 44 : 4} />
        {children}
      </MapContainer>
    </div>
  )
}
