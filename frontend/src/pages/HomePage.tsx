import { Link } from 'react-router-dom'
import { Layout } from '../components/Layout'

const PAGES = [
  {
    to: '/accident',
    title: 'Report an accident',
    text: 'For someone at the scene. Call 112, mark the place and answer four questions.',
  },
  {
    to: '/dispatcher',
    title: 'Dispatcher console',
    text: 'See incidents and answers, compare the times and send Stay or Meet. Needs the PIN.',
  },
  {
    to: '/admin/volunteers',
    title: 'Volunteers and hubs',
    text: 'Add volunteers and record what was checked by hand. Needs the PIN.',
  },
]

export function HomePage() {
  return (
    <Layout>
      <div className="mx-auto max-w-2xl">
        <p className="rounded-md border border-amber-400 px-4 py-2 text-sm text-amber-100">
          This is a prototype for a demo, not a real emergency service. In a real emergency, call
          112.
        </p>
        <h1 className="mt-6 text-3xl font-bold">Meet the Ambulance</h1>
        <p className="mt-3 text-slate-300">
          On rural roads, a trained volunteer may reach a crash victim before the ambulance. If a
          dispatcher decides so, the volunteer drives the victim to meet the ambulance on the way.
          We are testing whether this saves time.
        </p>
        <ul className="mt-6 divide-y divide-slate-700 rounded-lg border border-slate-700">
          {PAGES.map((page) => (
            <li key={page.to}>
              <Link to={page.to} className="block px-4 py-4 hover:bg-slate-900">
                <span className="text-lg font-semibold text-sky-300 underline underline-offset-4">
                  {page.title}
                </span>
                <span className="mt-1 block text-sm text-slate-300">{page.text}</span>
              </Link>
            </li>
          ))}
        </ul>
        <p className="mt-6 text-sm text-slate-300">
          Volunteers and ambulance drivers do not start here. They open a link from a text message
          or from the dispatcher. The text messages, the volunteers and the ambulance positions in
          this prototype are made up.
        </p>
      </div>
    </Layout>
  )
}
