const VOLUNTEER_ID_KEY = 'dispatch_volunteer_id'

export function getSelectedVolunteerId(): number | null {
  const raw = sessionStorage.getItem(VOLUNTEER_ID_KEY)
  if (!raw) return null
  const id = Number(raw)
  return Number.isFinite(id) ? id : null
}

export function setSelectedVolunteerId(id: number) {
  sessionStorage.setItem(VOLUNTEER_ID_KEY, String(id))
}

export function clearSelectedVolunteerId() {
  sessionStorage.removeItem(VOLUNTEER_ID_KEY)
}
