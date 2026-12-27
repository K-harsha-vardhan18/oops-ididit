// Plays the demo with two volunteers against the mock API in src/api/mock. Run with: npm test
import assert from 'node:assert/strict'
import { after, before, beforeEach, test } from 'node:test'
import { fileURLToPath } from 'node:url'
import { createServer } from 'vite'

const DEMO_PLACE = { latitude: 20.90441, longitude: 84.49491 }
const MEET = { instruction: 'MEET', confirmed: true, answersConfirmedByVoice: true }
const store = new Map()
const realNow = Date.now
let vite
let mock

before(async () => {
  globalThis.localStorage = {
    getItem: (key) => store.get(key) ?? null,
    setItem: (key, value) => store.set(key, value),
  }
  globalThis.window = { location: { origin: 'http://localhost' } }
  Object.defineProperty(globalThis, 'navigator', { value: { onLine: true }, configurable: true })
  vite = await createServer({
    root: fileURLToPath(new URL('..', import.meta.url)),
    server: { middlewareMode: true, hmr: false, watch: null },
    optimizeDeps: { noDiscovery: true },
    appType: 'custom',
    logLevel: 'error',
  })
  mock = await vite.ssrLoadModule('/src/api/mock/adapter.ts')
})

after(() => vite.close())

beforeEach(() => {
  store.clear()
  Date.now = realNow
})

/** @returns the answer, or the error code */
async function call(method, url, body) {
  try {
    const headers = { get: () => mock.MOCK_PIN }
    return (await mock.mockAdapter({ method, url, headers, data: body && JSON.stringify(body) })).data
  } catch (error) {
    return error.response.data.code
  }
}

const raise = () => call('post', '/dispatcher/incidents', { location: DEMO_PLACE })
const detail = (id) => call('get', `/dispatcher/incidents/${id}`)
const pathOf = (offer) => offer.linkPath.replace('/v/', '/volunteer/')
const answer = (offer, question, value) =>
  call('post', `${pathOf(offer)}/answers`, { question, value })
const wait = (seconds) => {
  const now = Date.now()
  Date.now = () => now + seconds * 1000
}

async function bothAccepted() {
  const { summary, nearest, driver } = await raise()
  await call('post', `${pathOf(nearest)}/accept`)
  await call('post', `${pathOf(driver)}/accept`)
  return { id: summary.id, nearest, driver }
}

test('the nearest volunteer and a driver are asked together', async () => {
  const incident = await raise()
  assert.equal(incident.offers.length, 2)
  assert.equal(incident.nearest.volunteerName, 'Demo First Aider')
  assert.equal(incident.driver.volunteerName, 'Demo Driver One')
})

test('Meet depends on the driver, and only the driver is told to drive', async () => {
  const { id, nearest, driver } = await bothAccepted()
  await call('post', `${pathOf(nearest)}/arrived`)
  await answer(nearest, 'TRAPPED', 'NO')
  assert.equal(await call('post', `/dispatcher/incidents/${id}/instructions`, MEET), 'MEET_BLOCKED')

  await call('post', `${pathOf(driver)}/arrived`)
  await answer(driver, 'TRAPPED', 'NO')
  const sent = await call('post', `/dispatcher/incidents/${id}/instructions`, MEET)
  assert.equal(sent.summary.instruction, 'MEET')
  assert.equal(sent.meetDriver.id, driver.id)
  assert.equal((await call('get', pathOf(driver))).notice.messageKey, 'notice.meet')
  const other = await call('get', pathOf(nearest))
  assert.equal(other.notice.messageKey, 'notice.meet.other')
  assert.equal(other.notice.meetingPoint, null)
  assert.deepEqual(other.routeToMeetingPoint, [])
  assert.equal(await call('post', `${pathOf(nearest)}/complete`), 'NOT_THE_DRIVER')
  assert.equal((await call('post', `${pathOf(driver)}/complete`)).status, 'COMPLETED')
})

test('the worse answer counts, and each volunteer acknowledges separately', async () => {
  const { id, nearest, driver } = await bothAccepted()
  await answer(nearest, 'BREATHING', 'NOT_SURE')
  await answer(driver, 'BREATHING', 'YES')
  const { currentAnswers, notices } = await detail(id)
  assert.equal(currentAnswers[0].value, 'NOT_SURE')
  assert.equal((await call('get', pathOf(driver))).ownAnswers[0].value, 'YES')

  await call('post', `${pathOf(nearest)}/acks`, { noticeId: notices[0].id })
  const acks = (await detail(id)).notices[0].acks.filter((a) => a.party === 'VOLUNTEER')
  assert.deepEqual(
    acks.map((a) => [a.volunteerName, a.acknowledgedAt !== null]),
    [['Demo First Aider', true], ['Demo Driver One', false]],
  )
})

test('if the driver leaves, the other one stays and only a driver is asked', async () => {
  const { id, nearest, driver } = await bothAccepted()
  await call('post', `${pathOf(driver)}/cancel`, {})
  const now = await detail(id)
  assert.equal(now.summary.status, 'ASSIGNED')
  assert.equal(now.nearest.id, nearest.id)
  assert.equal(now.nearest.status, 'ACCEPTED')
  assert.equal(now.notices.at(-1).messageKey, 'notice.volunteerChanged')
  assert.ok(now.driver === null || now.driver.status === 'ASSIGNED')
  assert.equal(now.summary.noDriverFound, now.driver === null)
})

test('those who did not answer are asked again after two minutes, three times at most', async () => {
  const { summary } = await raise()
  const asks = async () =>
    (await detail(summary.id)).offers.filter((o) => o.volunteerName === 'Demo Driver One').length
  for (let minute = 0; minute < 30; minute++) {
    wait(30)
    await detail(summary.id)
    if (minute === 1) assert.equal(await asks(), 1, 'not before the pause is over')
  }
  assert.equal(await asks(), 3)
  assert.equal((await detail(summary.id)).summary.noVolunteerAlert, true)
})
