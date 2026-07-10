import { Link, Outlet, useLocation } from 'react-router-dom'
import { Layout } from '../../components/Layout'

const tabs = [
  { to: '/admin/dashboard', label: 'Dashboard' },
  { to: '/admin/hubs', label: 'Hubs' },
  { to: '/admin/volunteers', label: 'Volunteers' },
]

export function AdminLayout() {
  const location = useLocation()
  const isDashboard = location.pathname.startsWith('/admin/dashboard')

  return (
    <Layout title="Admin" wide={isDashboard}>
      <div className="mb-6 flex gap-2 border-b border-slate-800 pb-4">
        {tabs.map((tab) => (
          <Link
            key={tab.to}
            to={tab.to}
            className={`rounded-lg px-4 py-2 text-sm font-medium transition ${
              location.pathname.startsWith(tab.to)
                ? 'bg-sky-600 text-white'
                : 'text-slate-400 hover:bg-slate-800 hover:text-white'
            }`}
          >
            {tab.label}
          </Link>
        ))}
      </div>
      <Outlet />
    </Layout>
  )
}
