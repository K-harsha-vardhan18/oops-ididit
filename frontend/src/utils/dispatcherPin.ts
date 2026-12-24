import { useSyncExternalStore } from 'react'

// Kept for this browser tab only. Never put the PIN in a URL.
const PIN_KEY = 'dispatcher_pin'
const listeners = new Set<() => void>()

export function getPin(): string | null {
  return sessionStorage.getItem(PIN_KEY)
}

export function setPin(pin: string) {
  sessionStorage.setItem(PIN_KEY, pin)
  listeners.forEach((listener) => listener())
}

export function clearPin() {
  sessionStorage.removeItem(PIN_KEY)
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export function usePin(): string | null {
  return useSyncExternalStore(subscribe, getPin)
}
