/** Marks something as made up. Every mock in this prototype carries one. */
export function MockLabel({ children }: { children?: React.ReactNode }) {
  return (
    <span className="inline-flex items-center gap-1.5 rounded border border-dashed border-amber-400 px-2 py-0.5 text-xs font-semibold text-amber-200">
      MOCK{children && <span className="font-normal">{children}</span>}
    </span>
  )
}
