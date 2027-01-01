import type { SpokenText } from '../../hooks/useSpokenText'
import type { Translate } from '../../utils/language'
import { SilentIcon, SpeakerIcon } from './icons'

/** Reads the text next to it aloud. Shown only if there is a recording. */
export function AudioButton({ t, spoken }: { t: Translate; spoken: SpokenText }) {
  if (!spoken.available) return null
  return (
    <button
      type="button"
      aria-label={t(spoken.playing ? 'audio.stop' : 'audio.play')}
      onClick={spoken.toggle}
      className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl border-2 border-slate-700 bg-white active:bg-slate-200"
    >
      {spoken.playing ? <SilentIcon className="h-8 w-8" /> : <SpeakerIcon className="h-8 w-8" />}
    </button>
  )
}
