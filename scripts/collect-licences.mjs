// Writes frontend/public/third-party-licences.txt: the licence text of every npm package whose code
// or styles end up in the built pages. It builds the pages in memory and looks at what went in,
// so tools that are only used while building are left out.
//
//   npm ci                                      in frontend/, first
//   node scripts/collect-licences.mjs           write the file
//   node scripts/collect-licences.mjs --check   fail if the committed file is out of date

import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const frontend = resolve(dirname(fileURLToPath(import.meta.url)), '..', 'frontend')
const output = join(frontend, 'public', 'third-party-licences.txt')
const vitePackage = join(frontend, 'node_modules', 'vite')
if (!existsSync(vitePackage)) {
  console.error('Run "npm ci" in frontend/ first.')
  process.exit(1)
}
const { build } = await import(pathToFileURL(join(vitePackage, 'dist', 'node', 'index.js')).href)

const folders = new Set()

/** Adds the package that a file belongs to. Files of our own are ignored. */
function addPackageOf(file) {
  const path = file.replace(/\0/g, '').split('?')[0].replaceAll('\\', '/')
  const match = path.match(/^(.*\/node_modules\/(?:@[^/]+\/)?[^/]+)\//)
  if (match) folders.add(match[1])
}

const noteWhatIsBundled = {
  name: 'note-what-is-bundled',
  generateBundle(_, bundle) {
    for (const chunk of Object.values(bundle)) {
      for (const [id, module] of Object.entries(chunk.modules ?? {})) {
        if (module.renderedLength === 0) continue
        // Small helpers that Vite writes into the pages itself.
        if (/^\0(vite\/|commonjsHelpers)/.test(id)) folders.add(vitePackage.replaceAll('\\', '/'))
        else addPackageOf(id)
      }
    }
    // Styles are taken out of the scripts, so they are not in the list above.
    for (const file of this.getWatchFiles()) {
      if (/\.css$/.test(file.split('?')[0])) addPackageOf(file)
    }
  },
}

await build({
  root: frontend,
  logLevel: 'warn',
  build: { write: false },
  plugins: [noteWhatIsBundled],
})

const packages = [...folders]
  .map((folder) => {
    const { name, version, license } = JSON.parse(readFileSync(join(folder, 'package.json'), 'utf8'))
    const files = readdirSync(folder)
      .filter((file) => /^(licen[cs]e|notice|copying)([.-].*)?$/i.test(file))
      .sort()
    if (files.length === 0) {
      throw new Error(`${name} ${version} has no licence file. Find its text and decide by hand.`)
    }
    const text = files.map((file) => readFileSync(join(folder, file), 'utf8').replace(/\r\n?/g, '\n').trim())
    return { title: `${name} ${version} (${license})`, text: text.join('\n\n') }
  })
  .sort((a, b) => (a.title < b.title ? -1 : 1))

const line = '='.repeat(80)
const content = [
  'Third-party licences',
  '',
  'Code and styles from these packages are part of the pages of Meet the Ambulance.',
  'This file is written by scripts/collect-licences.mjs. Do not edit it by hand.',
  '',
  ...packages.map(({ title }) => `- ${title}`),
  '',
  'Map data: © OpenStreetMap contributors, available under the Open Database License (ODbL) 1.0.',
  'https://www.openstreetmap.org/copyright',
  'https://opendatacommons.org/licenses/odbl/1-0/',
  'The roads, places and hospitals that come with the app are from OpenStreetMap. The online map images',
  'behind them are made from OpenStreetMap data and come from its server.',
  '',
  ...packages.flatMap(({ title, text }) => [line, title, line, '', text, '']),
].join('\n')

if (process.argv.includes('--check')) {
  const committed = existsSync(output) ? readFileSync(output, 'utf8').replace(/\r\n/g, '\n') : ''
  if (committed !== content) {
    console.error('third-party-licences.txt is out of date. Run: node scripts/collect-licences.mjs')
    process.exit(1)
  }
  console.log('third-party-licences.txt is up to date.')
} else {
  writeFileSync(output, content)
  console.log(`Wrote ${packages.length} licences to ${output}`)
}
