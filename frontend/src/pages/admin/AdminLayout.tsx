import { NavLink, Outlet } from 'react-router-dom'
import { PinGate } from '../../components/dispatcher/PinGate'
import { Layout } from '../../components/Layout'

const tabs = [
  { to: '/admin/hubs', label: 'Hubs' },
  { to: '/admin/volunteers', label: 'Volunteers' },
]

export function AdminLayout() {
  return (
    <Layout title="Admin" mock="made-up volunteers and hubs">
      <PinGate>
        <nav
          aria-label="Admin"
          className="mb-5 flex gap-2 border-b border-slate-800 pb-3 text-sm"
        >
          {tabs.map((tab) => (
            <NavLink
              key={tab.to}
              to={tab.to}
              className={({ isActive }) =>
                `rounded-md px-3 py-1.5 ${isActive ? 'bg-slate-700 text-white' : 'text-slate-300 hover:bg-slate-800'}`
              }
            >
              {tab.label}
            </NavLink>
          ))}
        </nav>
        <Outlet />
      </PinGate>
    </Layout>
  )
}
