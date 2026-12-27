import { useId, type ReactNode } from 'react'

/** A small "i" that explains a term. Opens on hover, on keyboard focus and on a tap. */
export function HelpTip({ about, children }: { about: string; children: ReactNode }) {
  const id = useId()
  return (
    <span className="group relative inline-flex">
      <button
        type="button"
        aria-label={`About: ${about}`}
        aria-describedby={id}
        className="-m-2 grid size-9 place-items-center text-slate-400 hover:text-white"
      >
        <svg viewBox="0 0 16 16" className="size-4" fill="none" stroke="currentColor" strokeWidth="1.2" aria-hidden>
          <circle cx="8" cy="8" r="6.4" />
          <path d="M8 7.3v3.6" strokeLinecap="round" />
          <circle cx="8" cy="5" r=".5" fill="currentColor" />
        </svg>
      </button>
      <span
        id={id}
        role="tooltip"
        className="pointer-events-none invisible absolute top-full right-0 z-20 mt-1 w-64 rounded-lg bg-slate-700 px-3 py-2 text-left text-xs leading-relaxed font-normal text-slate-100 shadow-lg group-focus-within:visible group-hover:visible"
      >
        {children}
      </span>
    </span>
  )
}
