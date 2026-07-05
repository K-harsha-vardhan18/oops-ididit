type BadgeVariant = 'default' | 'success' | 'warning' | 'danger' | 'info'

const variantStyles: Record<BadgeVariant, string> = {
  default: 'bg-slate-700 text-slate-200',
  success: 'bg-emerald-900/60 text-emerald-300 ring-1 ring-emerald-700',
  warning: 'bg-amber-900/60 text-amber-300 ring-1 ring-amber-700',
  danger: 'bg-red-900/60 text-red-300 ring-1 ring-red-700',
  info: 'bg-sky-900/60 text-sky-300 ring-1 ring-sky-700',
}

interface StatusBadgeProps {
  label: string
  variant?: BadgeVariant
}

export function StatusBadge({ label, variant = 'default' }: StatusBadgeProps) {
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ${variantStyles[variant]}`}
    >
      {label.replace(/_/g, ' ')}
    </span>
  )
}

export function requestStatusVariant(
  status: string,
): BadgeVariant {
  switch (status) {
    case 'ASSIGNED':
      return 'success'
    case 'COMPLETED':
      return 'info'
    case 'UNASSIGNED':
      return 'danger'
    default:
      return 'warning'
  }
}

export function volunteerStatusVariant(status: string): BadgeVariant {
  switch (status) {
    case 'AVAILABLE':
      return 'success'
    case 'BUSY':
      return 'warning'
    case 'INACTIVE':
      return 'default'
    default:
      return 'default'
  }
}
