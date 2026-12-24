import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'
import { markerIcon } from './map/markerIcon'

interface RequestMapProps {
  latitude: number
  longitude: number
  label?: string
  height?: string
}

export function RequestMap({
  latitude,
  longitude,
  label = 'Incident location',
  height = '320px',
}: RequestMapProps) {
  return (
    <div className="overflow-hidden rounded-xl ring-1 ring-slate-700">
      <MapContainer
        center={[latitude, longitude]}
        zoom={16}
        style={{ height, width: '100%' }}
        scrollWheelZoom={false}
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <Marker position={[latitude, longitude]} icon={markerIcon}>
          <Popup>{label}</Popup>
        </Marker>
      </MapContainer>
    </div>
  )
}
