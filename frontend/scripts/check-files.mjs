import { readFileSync, readdirSync } from 'node:fs'
import { join, relative } from 'node:path'

const MAX_LINES = 300

function findCodeFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
    const entryPath = join(directory, entry.name)
    if (entry.isDirectory()) return findCodeFiles(entryPath)
    return entry.isFile() && /\.(vue|js)$/.test(entry.name)
      ? [entryPath]
      : []
  })
}

const oversizedFiles = findCodeFiles('src')
  .map(filename => ({
    filename: relative(process.cwd(), filename),
    lines: readFileSync(filename, 'utf8').split('\n').length,
  }))
  .filter(file => file.lines > MAX_LINES)

if (oversizedFiles.length) {
  console.error(`Files over ${MAX_LINES} lines:`)
  oversizedFiles.forEach(file => {
    console.error(`- ${file.filename}: ${file.lines}`)
  })
  process.exit(1)
}

console.log(`File size check OK (max ${MAX_LINES} lines)`)
