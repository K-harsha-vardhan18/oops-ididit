import type { ButtonHTMLAttributes } from 'react'

const STYLES = {
  primary: 'border-blue-800 bg-blue-800 text-white active:bg-blue-950',
  danger: 'border-red-700 bg-red-700 text-white active:bg-red-900',
  dark: 'border-slate-900 bg-slate-900 text-white active:bg-slate-700',
  outline: 'border-slate-700 bg-white text-slate-900 active:bg-slate-200',
}

interface BigButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  look?: keyof typeof STYLES
}

/** A button that is easy to hit outdoors with shaking hands. */
export function BigButton({ look = 'outline', className = '', ...props }: BigButtonProps) {
  return (
    <button
      type="button"
      {...props}
      className={`flex min-h-14 w-full items-center justify-center gap-3 rounded-xl border-2 px-4 py-3 text-lg font-bold disabled:opacity-50 ${STYLES[look]} ${className}`}
    />
  )
}
