// Small building blocks for the dispatcher and admin pages.
import type { ButtonHTMLAttributes, ReactNode } from 'react'
import { inputClass } from '../utils/styles'

const BUTTON_STYLES = {
  primary: 'border-sky-600 bg-sky-600 text-white hover:bg-sky-500',
  secondary: 'border-slate-600 bg-slate-800 text-slate-100 hover:bg-slate-700',
  danger: 'border-red-500 bg-transparent text-red-200 hover:bg-red-950',
}

const BUTTON_SIZES = {
  small: 'px-2 py-0.5 text-xs',
  normal: 'px-3 py-1.5 text-sm',
  large: 'min-w-32 px-4 py-2.5 text-base',
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  look?: keyof typeof BUTTON_STYLES
  size?: keyof typeof BUTTON_SIZES
}

export function Button({
  look = 'secondary',
  size = 'normal',
  className = '',
  ...props
}: ButtonProps) {
  return (
    <button
      type="button"
      {...props}
      className={`rounded-md border font-medium disabled:cursor-not-allowed disabled:opacity-50 ${BUTTON_SIZES[size]} ${BUTTON_STYLES[look]} ${className}`}
    />
  )
}

interface PanelProps {
  title: string
  aside?: ReactNode
  children: ReactNode
}

export function Panel({ title, aside, children }: PanelProps) {
  return (
    <section className="rounded-lg border border-slate-700 bg-slate-900">
      <header className="flex min-h-11 flex-wrap items-center justify-between gap-2 border-b border-slate-700 px-4 py-2">
        <h2 className="text-sm font-semibold">{title}</h2>
        {aside}
      </header>
      <div className="p-4">{children}</div>
    </section>
  )
}

interface FieldProps {
  label: string
  children: ReactNode
}

export function Field({ label, children }: FieldProps) {
  return (
    <label className="block text-sm text-slate-300">
      <span className="mb-1 block">{label}</span>
      {children}
    </label>
  )
}

export function PhoneInput({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  return (
    <input
      type="tel"
      inputMode="numeric"
      pattern="\d{10}"
      maxLength={10}
      title="Enter a 10-digit phone number"
      placeholder="0000000001"
      value={value}
      onChange={(e) => onChange(e.target.value.replace(/\D/g, '').slice(0, 10))}
      className={inputClass}
    />
  )
}
