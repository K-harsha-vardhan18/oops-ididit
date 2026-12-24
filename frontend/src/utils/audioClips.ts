import type { MessageKey } from '../i18n'
import type { Language } from '../types/incident'

/** One entry per file, so that a missing file is asked for only once. */
const clips = new Map<string, Promise<string | null>>()

/** Address of a recorded text, or null if there is no recording. See public/audio/README.md. */
export function loadClip(language: Language, key: MessageKey): Promise<string | null> {
  const path = `/audio/${language.toLowerCase()}/${key}.mp3`
  const known = clips.get(path)
  if (known) return known
  const clip = fetchClip(path).catch(() => {
    // No connection: the file may exist, so ask again next time.
    clips.delete(path)
    return null
  })
  clips.set(path, clip)
  return clip
}

async function fetchClip(path: string): Promise<string | null> {
  const response = await fetch(path)
  if (response.status >= 500) throw new Error('Server not reachable')
  // Some servers answer with the app page and status 200 when a file is missing.
  const isAudio = response.headers.get('Content-Type')?.startsWith('audio/') ?? false
  return response.ok && isAudio ? URL.createObjectURL(await response.blob()) : null
}

let player: HTMLAudioElement | null = null
let stopCurrent: (() => void) | null = null

/**
 * Plays recordings one after the other and stops whatever was playing. Call it only after a tap.
 * Returns a function that stops them. `onEnd` is called once, however it ends.
 */
export function playClips(urls: string[], onEnd: (failed: boolean) => void): () => void {
  stopCurrent?.()
  const audio = (player ??= new Audio())
  const queue = [...urls]

  function end(failed: boolean) {
    if (stopCurrent !== stop) return
    stopCurrent = null
    audio.pause()
    onEnd(failed)
  }
  const stop = () => end(false)
  function next() {
    const url = queue.shift()
    if (!url) return end(false)
    audio.src = url
    audio.play().catch(() => end(true))
  }

  stopCurrent = stop
  audio.onended = next
  next()
  return stop
}
