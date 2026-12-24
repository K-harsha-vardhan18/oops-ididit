import { Link } from 'react-router-dom'
import { Layout } from '../components/Layout'

export function HomePage() {
  return (
    <Layout>
      <div className="mx-auto max-w-2xl text-center">
        <p className="mb-2 text-sm font-medium uppercase tracking-widest text-sky-400">
          Campus Emergency Response
        </p>
        <h1 className="mb-4 text-4xl font-bold tracking-tight">
          Volunteer Dispatch System
        </h1>
        <p className="mb-10 text-slate-400">
          Request help, respond as a volunteer, or manage hubs and responders.
        </p>

        <div className="grid gap-4 sm:grid-cols-3">
          <Link
            to="/user/request"
            className="group rounded-2xl border border-slate-800 bg-slate-900 p-6 text-left transition hover:border-sky-700 hover:bg-slate-800/80"
          >
            <div className="mb-3 text-2xl">🆘</div>
            <h2 className="mb-1 font-semibold group-hover:text-sky-300">
              I need help
            </h2>
            <p className="text-sm text-slate-400">
              Submit an emergency request with your location
            </p>
          </Link>

          <Link
            to="/volunteer"
            className="group rounded-2xl border border-slate-800 bg-slate-900 p-6 text-left transition hover:border-emerald-700 hover:bg-slate-800/80"
          >
            <div className="mb-3 text-2xl">🙋</div>
            <h2 className="mb-1 font-semibold group-hover:text-emerald-300">
              I&apos;m a volunteer
            </h2>
            <p className="text-sm text-slate-400">
              View offers, accept assignments, see incident pin
            </p>
          </Link>

          <Link
            to="/admin/volunteers"
            className="group rounded-2xl border border-slate-800 bg-slate-900 p-6 text-left transition hover:border-violet-700 hover:bg-slate-800/80"
          >
            <div className="mb-3 text-2xl">⚙️</div>
            <h2 className="mb-1 font-semibold group-hover:text-violet-300">
              Admin
            </h2>
            <p className="text-sm text-slate-400">
              Manage response hubs and volunteers
            </p>
          </Link>
        </div>
      </div>
    </Layout>
  )
}
