import { Link } from 'react-router-dom'

interface LayoutProps {
  children: React.ReactNode
  title?: string
  wide?: boolean
}

export function Layout({ children, title, wide = false }: LayoutProps) {
  const containerClass = wide ? 'max-w-[1600px]' : 'max-w-5xl'

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="border-b border-slate-800 bg-slate-900/80 backdrop-blur">
        <div className={`mx-auto flex ${containerClass} items-center justify-between px-4 py-4`}>
          <Link to="/" className="text-lg font-semibold tracking-tight">
            Emergency Dispatch
          </Link>
          <nav className="flex gap-4 text-sm text-slate-400">
            <Link to="/user/request" className="hover:text-white">
              Request Help
            </Link>
            <Link to="/volunteer" className="hover:text-white">
              Volunteer
            </Link>
            <Link to="/admin/volunteers" className="hover:text-white">
              Admin
            </Link>
          </nav>
        </div>
      </header>
      <main className={`mx-auto ${containerClass} px-4 py-8`}>
        {title && (
          <h1 className="mb-6 text-2xl font-bold tracking-tight">{title}</h1>
        )}
        {children}
      </main>
    </div>
  )
}
