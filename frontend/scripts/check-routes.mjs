import { readFileSync, readdirSync } from 'node:fs'
import { join } from 'node:path'

const pagesConfig = JSON.parse(readFileSync('src/pages.json', 'utf8'))
const registeredRoutes = new Set(
  pagesConfig.pages.map(page => `/${page.path}`),
)

for (const group of pagesConfig.subPackages || []) {
  group.pages.forEach(page => {
    registeredRoutes.add(`/${group.root}/${page.path}`)
  })
}

function findCodeFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
    const entryPath = join(directory, entry.name)
    if (entry.isDirectory()) return findCodeFiles(entryPath)
    return entry.isFile() && /\.(vue|js)$/.test(entry.name)
      ? [entryPath]
      : []
  })
}

const routePattern =
  /["'`](\/pages\/[A-Za-z0-9_/-]+|\/packages\/[A-Za-z0-9_/-]+)["'`]/g
const referencedRoutes = new Set()

findCodeFiles('src').forEach(filename => {
  const source = readFileSync(filename, 'utf8')
  for (const match of source.matchAll(routePattern)) {
    referencedRoutes.add(match[1])
  }
})

const missingRoutes = [...referencedRoutes].filter(
  route => !registeredRoutes.has(route),
)

if (missingRoutes.length) {
  console.error('Unregistered route references:')
  missingRoutes.forEach(route => console.error(`- ${route}`))
  process.exit(1)
}

console.log(`Route references OK (${referencedRoutes.size})`)
