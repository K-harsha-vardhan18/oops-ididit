/**
 * Starts the service worker (public/sw.js), which lets the phone pages open without a network. Only in
 * production builds. The address holds the names of this build's files, so a new build is noticed.
 */
export function registerServiceWorker() {
  if (!import.meta.env.PROD || !('serviceWorker' in navigator)) return
  const files = document.querySelectorAll('script[src^="/assets/"], link[href^="/assets/"]')
  const build = Array.from(files, (file) => file.getAttribute('src') ?? file.getAttribute('href') ?? '')
    .map((path) => path.replace('/assets/', ''))
    .join(',')
  // After loading, so that it does not slow down the page on a weak network.
  window.addEventListener('load', () => {
    navigator.serviceWorker.register(`/sw.js?build=${encodeURIComponent(build)}`).catch(() => {
      // The page works without it; it just cannot be reopened offline.
    })
  })
}
