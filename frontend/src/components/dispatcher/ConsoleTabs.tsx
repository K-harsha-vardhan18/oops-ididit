import { NavLink } from 'react-router-dom'

const TABS = [
  { to: '/dispatcher', label: 'Incidents' },
  { to: '/dispatcher/sms', label: 'Text messages' },
  { to: '/dispatcher/analytics', label: 'Analytics' },
]

export function ConsoleTabs() {
  return (
    <nav aria-label="Dispatcher" className="mb-5 flex gap-2 border-b border-slate-800 pb-3 text-sm">
      {TABS.map((tab) => (
        <NavLink
          key={tab.to}
          to={tab.to}
          end
          className={({ isActive }) =>
            `rounded-md px-3 py-1.5 ${isActive ? 'bg-slate-700 text-white' : 'text-slate-300 hover:bg-slate-800'}`
          }
        >
          {tab.label}
        </NavLink>
      ))}
    </nav>
  )
}
