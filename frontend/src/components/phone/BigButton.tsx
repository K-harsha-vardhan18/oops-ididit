import type { ButtonHTMLAttributes } from 'react'

const LOOKS = {
  primary: 'border-blue-800 bg-blue-800 text-white active:bg-blue-950',
  dark: 'border-slate-900 bg-slate-900 text-white active:bg-slate-700',
  outline: 'border-slate-700 bg-white text-slate-900 active:bg-slate-200',
}

const SIZES = {
  normal: 'min-h-14 text-lg',
  large: 'min-h-20 text-2xl',
  huge: 'min-h-28 text-3xl',
}

interface BigButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  look?: keyof typeof LOOKS
  size?: keyof typeof SIZES
}

/** A button that is easy to hit outdoors with shaking hands. */
export function BigButton({ look = 'outline', size = 'normal', ...props }: BigButtonProps) {
  return (
    <button
      type="button"
      {...props}
      className={`flex w-full items-center justify-center gap-3 rounded-xl border-2 px-4 py-3 font-bold disabled:opacity-50 ${SIZES[size]} ${LOOKS[look]}`}
    />
  )
}
