import { useEffect, useRef, useState } from 'react'
import type { MessageKey } from '../i18n'
import type { Language } from '../types/incident'
import { loadClip, playClips } from '../utils/audioClips'

export interface SpokenText {
  /** False if there is no recording. Then show the text only. */
  available: boolean
  playing: boolean
  toggle: () => void
}

/**
 * The recording of the texts on screen, if the team has made one. The first text must have one; the
 * others are played after it if they do. Stops when the text changes, so nobody hears an old one.
 */
export function useSpokenText(language: Language | undefined, keys: MessageKey[]): SpokenText {
  const id = language ? [language, ...keys].join(' ') : ''
  const [clips, setClips] = useState<{ id: string; urls: string[] }>({ id: '', urls: [] })
  const [playing, setPlaying] = useState(false)
  const stop = useRef<(() => void) | null>(null)

  useEffect(() => {
    if (!id) return
    let current = true
    const [spoken, ...texts] = id.split(' ') as [Language, ...MessageKey[]]
    void Promise.all(texts.map((key) => loadClip(spoken, key))).then(([first, ...others]) => {
      if (current) setClips({ id, urls: first ? [first, ...others.filter((url) => url !== null)] : [] })
    })
    return () => {
      current = false
      stop.current?.()
    }
  }, [id])

  const urls = clips.id === id ? clips.urls : []

  function toggle() {
    if (playing) return stop.current?.()
    setPlaying(true)
    stop.current = playClips(urls, (failed) => {
      setPlaying(false)
      // A file that cannot be played counts as missing.
      if (failed) setClips({ id, urls: [] })
    })
  }

  return { available: urls.length > 0, playing, toggle }
}
