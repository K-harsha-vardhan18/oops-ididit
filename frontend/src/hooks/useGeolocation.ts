import { useCallback, useState } from 'react'
import type { GeoPoint } from '../types/incident'

interface GeolocationState {
  latitude: number | null
  longitude: number | null
  loading: boolean
  error: string | null
}

/** Finds the device location when asked. Browsers allow this only on HTTPS and localhost. */
export function useGeolocation(onFound?: (location: GeoPoint) => void) {
  const [state, setState] = useState<GeolocationState>({
    latitude: null,
    longitude: null,
    loading: false,
    error: null,
  })

  const capture = useCallback(() => {
    if (!navigator.geolocation) {
      setState((s) => ({
        ...s,
        error: 'Geolocation is not supported by this browser',
      }))
      return
    }

    setState((s) => ({ ...s, loading: true, error: null }))

    navigator.geolocation.getCurrentPosition(
      (position) => {
        setState({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          loading: false,
          error: null,
        })
        onFound?.({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
        })
      },
      (err) => {
        setState((s) => ({
          ...s,
          loading: false,
          error: err.message || 'Unable to retrieve location',
        }))
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 },
    )
  }, [onFound])

  const setManual = useCallback((latitude: number, longitude: number) => {
    setState({ latitude, longitude, loading: false, error: null })
  }, [])

  const reset = useCallback(() => {
    setState({
      latitude: null,
      longitude: null,
      loading: false,
      error: null,
    })
  }, [])

  return { ...state, capture, setManual, reset }
}
