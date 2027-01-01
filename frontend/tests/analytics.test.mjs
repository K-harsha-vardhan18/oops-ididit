// Checks the numbers of the analytics page. Run with: npm test
// The expected answers are worked out here from the raw rows, without the page's own sums.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import * as analytics from '../src/utils/analytics.ts'

const sample = JSON.parse(
  readFileSync(new URL('../src/data/analytics-sample.json', import.meta.url), 'utf8'),
)
const column = Object.fromEntries(sample.columns.map((name, i) => [name, i]))
const incidents = sample.rows.map(analytics.toIncident)
const sum = (numbers) => numbers.reduce((total, n) => total + n, 0)

/** Another way to find the middle: drop the lowest and the highest until one or two are left. */
function middle(numbers) {
  const left = [...numbers].sort((a, b) => a - b)
  while (left.length > 2) {
    left.shift()
    left.pop()
  }
  return sum(left) / left.length
}

const close = (actual, expected) =>
  assert.ok(Math.abs(actual - expected) < 1e-9, `${actual} is not ${expected}`)

test('the sample says that it is made up and is complete', () => {
  assert.equal(sample.about.madeUp, true)
  assert.equal(sample.days, 2 * 7 * Math.max(...analytics.RANGES), 'room for the prior period')
  for (const row of sample.rows) {
    assert.equal(row.length, sample.columns.length)
    assert.ok(row[column.day] >= 0 && row[column.day] < sample.days)
    assert.ok(row[column.place] in sample.places)
  }
})

test('each named field comes from the column with the same name', () => {
  sample.rows.slice(0, 50).forEach((row, i) => {
    for (const name of sample.columns) assert.equal(incidents[i][name], row[column[name]])
  })
})

test('median, also without values', () => {
  assert.equal(analytics.median([]), null)
  assert.equal(analytics.median([7]), 7)
  assert.equal(analytics.median([9, 1, 2]), 2)
  assert.equal(analytics.median([10, 1, 2, 4]), 3)
})

for (const weeks of analytics.RANGES) {
  const from = sample.days - weeks * 7
  const rows = sample.rows.filter((row) => row[column.day] >= from)
  const chosen = analytics.between(incidents, from, sample.days)

  test(`${weeks} weeks: headline numbers`, () => {
    const value = (metric) => analytics.measure(metric, chosen).value
    assert.equal(value('incidents'), rows.length)
    close(value('firstHelper'), middle(rows.map((row) => row[column.firstHelper])))
    close(value('paramedic'), middle(rows.map((row) => row[column.paramedic])))
    const accepted = rows.filter((row) => row[column.stage] !== 0).length
    close(value('offersAccepted'), (accepted / sum(rows.map((row) => row[column.offers]))) * 100)
  })

  test(`${weeks} weeks: chart, places and funnel add up to the headline`, () => {
    for (const onePlace of [false, true]) {
      const size = analytics.bucketDays(weeks, onePlace)
      assert.equal((weeks * 7) % size, 0, 'every point covers the same number of days')
      const points = analytics.buckets('incidents', chosen, from, sample.days, size)
      assert.equal(sum(points.map((point) => point.value)), rows.length)
    }
    const places = analytics.byPlace(chosen, sample.places.length)
    assert.equal(sum(places.map((place) => place.incidents)), rows.length)

    const funnel = analytics.funnel(chosen)
    assert.equal(funnel[0], rows.length)
    assert.deepEqual(funnel, [...funnel].sort((a, b) => b - a), 'no step is larger than the one before')
    assert.equal(funnel.at(-1), analytics.meetTimes(chosen).incidents)
  })
}

const made = (place, firstHelper, count) =>
  Array.from({ length: count }, () => ({ place, firstHelper }))

test('places: slowest first, flagged above the target only, few incidents last', () => {
  const target = analytics.TARGETS.firstHelper
  const rows = analytics.byPlace(
    [...made(0, target, 5), ...made(1, target + 0.1, 5), ...made(2, 90, 4)],
    4,
  )
  assert.deepEqual(rows.map((row) => row.place), [1, 0, 2, 3])
  assert.deepEqual(rows.map((row) => row.overTarget), [true, false, false, false])
  assert.equal(rows[3].value, null)
})

test('a period without incidents has no value and breaks the line', () => {
  const points = analytics.buckets(
    'firstHelper',
    [0, 1, 3].map((day) => ({ day, firstHelper: 5 })),
    0,
    4,
    1,
  )
  assert.equal(points[2].value, null)
  assert.deepEqual(analytics.runs(points), [[0, 1], [3]])
})

test('alerts are counted one by one', () => {
  assert.deepEqual(analytics.alertCounts([{ alerts: 0b00011 }, { alerts: 0b10001 }]), [2, 1, 0, 0, 1])
})

test('axis steps are round and cover the highest value', () => {
  assert.deepEqual(analytics.niceTicks(19), [0, 5, 10, 15, 20])
  assert.deepEqual(analytics.niceTicks(0), [0, 1])
})
