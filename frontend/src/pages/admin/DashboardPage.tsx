import { useEffect, useRef, useState } from 'react'
import { embedDashboard } from '@superset-ui/embedded-sdk'
import { supersetApi } from '../../api/superset'
import { getErrorMessage } from '../../api/client'
import { ErrorAlert } from '../../components/ErrorAlert'
import { LoadingSpinner } from '../../components/LoadingSpinner'

function getSupersetConfig() {
  const domain = import.meta.env.VITE_SUPERSET_DOMAIN?.trim()
  const dashboardId = import.meta.env.VITE_SUPERSET_DASHBOARD_ID?.trim()
  const dashboardUrl = import.meta.env.VITE_SUPERSET_DASHBOARD_URL?.trim()
  return { domain, dashboardId, dashboardUrl }
}

export function DashboardPage() {
  const containerRef = useRef<HTMLDivElement>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const { domain, dashboardId, dashboardUrl } = getSupersetConfig()

  useEffect(() => {
    if (!domain || !dashboardId || !containerRef.current) {
      setLoading(false)
      return
    }

    const mountPoint = containerRef.current
    let active = true
    let embeddedDashboard: Awaited<ReturnType<typeof embedDashboard>> | undefined

    setLoading(true)
    setError('')

    embedDashboard({
      id: dashboardId,
      supersetDomain: domain,
      mountPoint,
      fetchGuestToken: () => supersetApi.getGuestToken(),
      debug: import.meta.env.DEV,
      dashboardUiConfig: {
        hideTitle: true,
        filters: { expanded: false },
        urlParams: { standalone: '1' },
      },
    })
      .then((handle) => {
        if (!active) {
          handle.unmount()
          return
        }

        embeddedDashboard = handle
        const iframe = mountPoint.querySelector('iframe')
        if (iframe) {
          iframe.style.width = '100%'
          iframe.style.minHeight = '80vh'
          iframe.style.border = '0'
        }
        setLoading(false)
      })
      .catch((err) => {
        if (!active) return
        setError(getErrorMessage(err))
        setLoading(false)
      })

    return () => {
      active = false
      embeddedDashboard?.unmount()
    }
  }, [domain, dashboardId])

  if (!domain || !dashboardId) {
    return (
      <div className="rounded-xl border border-amber-800/50 bg-amber-950/20 p-6">
        <h2 className="text-lg font-semibold text-amber-200">
          Superset dashboard not configured
        </h2>
        <p className="mt-2 text-sm text-slate-300">
          Set these in <code className="rounded bg-slate-800 px-1.5 py-0.5">frontend/.env</code>:
        </p>
        <pre className="mt-4 overflow-x-auto rounded-lg border border-slate-800 bg-slate-900 p-4 text-sm text-slate-300">
          {`VITE_SUPERSET_DOMAIN=http://localhost:8088
VITE_SUPERSET_DASHBOARD_ID=your-embed-dashboard-uuid`}
        </pre>
      </div>
    )
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-4">
        <p className="text-sm text-slate-400">
          Analytics powered by Apache Superset
        </p>
        {dashboardUrl && (
          <a
            href={dashboardUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="shrink-0 text-sm text-sky-400 hover:text-sky-300"
          >
            Open in Superset
          </a>
        )}
      </div>

      <ErrorAlert message={error} />

      <div className="relative overflow-hidden rounded-xl border border-slate-800 bg-slate-900">
        {loading && (
          <div className="absolute inset-0 z-10 flex items-center justify-center bg-slate-900/80">
            <LoadingSpinner />
          </div>
        )}
        <div ref={containerRef} className="min-h-[80vh] w-full" />
      </div>

      {!error && !loading && (
        <p className="text-xs text-slate-500">
          Embedded view uses a guest token — no separate Superset login is
          required in the admin app.
        </p>
      )}
    </div>
  )
}
