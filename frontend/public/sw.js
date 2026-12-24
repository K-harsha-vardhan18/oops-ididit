// Lets the phone pages open without a network. Written by hand, no library.
//
// It keeps one copy of the app page, under the fixed address "/", and the files that page needs.
// It never touches /api, and no address with a link token is ever stored.
//
// The page registers this file as /sw.js?build=<names of its files>. Vite puts a hash in those names,
// so every new build installs again, gets a cache of its own and deletes the older ones.

const PREFIX = 'meet-ambulance-'
const CACHE = PREFIX + (new URL(self.location.href).searchParams.get('build') ?? 'unknown')
const APP_PAGE = '/'
/** The pages people open from a link or a sticker. Other pages fail as usual without a network. */
const PHONE_PAGES = /^\/(accident\/?$|[rva]\/)/
/** On a very weak network, show the saved page after this time instead of a blank screen. */
const PAGE_TIMEOUT_MS = 5000

self.addEventListener('install', (event) => {
  event.waitUntil(saveApp().then(() => self.skipWaiting()))
})

self.addEventListener('activate', (event) => {
  event.waitUntil(deleteOldCaches().then(() => self.clients.claim()))
})

self.addEventListener('fetch', (event) => {
  const { request } = event
  const url = new URL(request.url)
  if (request.method !== 'GET' || url.origin !== self.location.origin) return
  if (request.mode === 'navigate') {
    if (PHONE_PAGES.test(url.pathname)) event.respondWith(openPage(request))
  } else if (url.pathname.startsWith('/assets/')) {
    event.respondWith(loadAsset(request))
  } else if (url.pathname.startsWith('/audio/')) {
    event.respondWith(loadClip(request))
  }
})

/**
 * Downloads the page and its files itself, because the page has already loaded them before this
 * worker existed. If anything is missing, installing fails and the previous version stays.
 */
async function saveApp() {
  const page = await fetch(APP_PAGE, { cache: 'reload' })
  const html = await page.clone().text()
  const files = new Set(Array.from(html.matchAll(/(?:src|href)="(\/assets\/[^"]+)"/g), (m) => m[1]))
  if (!page.ok || files.size === 0) throw new Error('This is not the app page')

  const cache = await caches.open(CACHE)
  await Promise.all(
    Array.from(files, async (file) => {
      const response = await fetch(file)
      if (!isFile(response)) throw new Error(`Missing file: ${file}`)
      await cache.put(file, response)
    }),
  )
  await cache.put(APP_PAGE, page)
}

async function deleteOldCaches() {
  const names = await caches.keys()
  await Promise.all(
    names.filter((name) => name.startsWith(PREFIX) && name !== CACHE).map((name) => caches.delete(name)),
  )
}

/** Always asks the network first, so nobody stays on an old version while there is a connection. */
async function openPage(request) {
  const network = fetch(request)
  const timeout = new Promise((_, reject) => setTimeout(reject, PAGE_TIMEOUT_MS))
  try {
    const page = await Promise.race([network, timeout])
    if (page.status < 500) return page
  } catch {
    // No network, or too slow.
  }
  return (await saved(APP_PAGE)) ?? network
}

/** The hash in the name changes with the content, so a saved file is never out of date. */
async function loadAsset(request) {
  const file = await saved(request)
  if (file) return file
  const response = await fetch(request)
  if (isFile(response)) await keep(request, response)
  return response
}

/** Recordings have no hash, so ask the network first and use the saved one only without a connection. */
async function loadClip(request) {
  try {
    const response = await fetch(request)
    if (response.status === 200 && isFile(response)) await keep(request, response)
    return response
  } catch (error) {
    const clip = await saved(request)
    if (clip) return clip
    throw error
  }
}

/** Some servers answer with the app page and status 200 when a file is missing. */
function isFile(response) {
  return response.ok && !(response.headers.get('Content-Type') ?? '').startsWith('text/html')
}

async function saved(request) {
  const cache = await caches.open(CACHE)
  return cache.match(request, { ignoreVary: true })
}

async function keep(request, response) {
  const cache = await caches.open(CACHE)
  await cache.put(request, response.clone())
}
