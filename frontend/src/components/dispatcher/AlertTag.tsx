export function AlertTag({ children }: { children: React.ReactNode }) {
  return (
    <span className="inline-block rounded bg-red-600 px-2 py-0.5 text-xs font-bold text-white">
      {children}
    </span>
  )
}
