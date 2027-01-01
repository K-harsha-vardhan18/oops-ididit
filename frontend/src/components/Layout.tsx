import { Link, NavLink } from 'react-router-dom'
import { MockLabel } from './MockLabel'

interface LayoutProps {
  children: React.ReactNode
  title?: string
  wide?: boolean
  /** Says what is made up on this page. */
  mock?: string
}

const LINKS = [
  { to: '/accident', label: 'Report an accident' },
  { to: '/dispatcher', label: 'Dispatcher' },
  { to: '/admin/volunteers', label: 'Admin' },
]

export function Layout({ children, title, wide = false, mock }: LayoutProps) {
  const containerClass = wide ? 'max-w-[1600px]' : 'max-w-5xl'

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="border-b border-slate-800 bg-slate-900">
        <div
          className={`mx-auto flex ${containerClass} flex-wrap items-center justify-between gap-x-6 gap-y-2 px-4 py-3`}
        >
          <Link to="/" className="font-semibold">
            Meet the Ambulance
          </Link>
          <nav className="flex gap-4 text-sm text-slate-300">
            {LINKS.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) =>
                  isActive ? 'text-white underline underline-offset-4' : 'hover:text-white'
                }
              >
                {link.label}
              </NavLink>
            ))}
          </nav>
        </div>
      </header>
      <main className={`mx-auto ${containerClass} px-4 py-6`}>
        {(title || mock) && (
          <div className="mb-5 flex flex-wrap items-center gap-3">
            {title && <h1 className="text-xl font-bold">{title}</h1>}
            {mock && <MockLabel>{mock}</MockLabel>}
          </div>
        )}
        {children}
      </main>
      <footer className={`mx-auto ${containerClass} px-4 pb-6 text-xs text-slate-400`}>
        <a href="/third-party-licences.txt" className="underline">
          Licences of the libraries and map data
        </a>
      </footer>
    </div>
  )
}
