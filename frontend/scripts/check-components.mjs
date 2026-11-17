import { readdirSync, readFileSync } from 'node:fs'
import { join, relative } from 'node:path'
import { pathToFileURL } from 'node:url'
import { compileScript, compileTemplate, parse } from '@vue/compiler-sfc'
import { compileString } from 'sass'

const sourceRoot = join(process.cwd(), 'src')

function findVueFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
    const entryPath = join(directory, entry.name)
    if (entry.isDirectory()) return findVueFiles(entryPath)
    return entry.isFile() && entry.name.endsWith('.vue') ? [entryPath] : []
  })
}

let hasFailure = false
const vueFiles = findVueFiles(sourceRoot)

for (const filename of vueFiles) {
  const source = readFileSync(filename, 'utf8')
  const label = relative(process.cwd(), filename)

  if (source.includes('必填')) {
    hasFailure = true
    console.error(`FAIL ${label}`)
    console.error('必填标识应使用 REQUIRED 和 pm-required-label。')
  }

  const requiredLabelPattern = /<text\b([^>]*)>\s*REQUIRED\s*<\/text>/g
  for (const match of source.matchAll(requiredLabelPattern)) {
    if (!/\bpm-required-label\b/.test(match[1])) {
      hasFailure = true
      console.error(`FAIL ${label}`)
      console.error('REQUIRED 标识必须复用 pm-required-label。')
    }
  }
}

for (const filename of vueFiles) {
  const source = readFileSync(filename, 'utf8')
  const { descriptor, errors } = parse(source, { filename })
  const label = relative(process.cwd(), filename)

  if (errors.length > 0) {
    hasFailure = true
    console.error(`FAIL ${label}`)
    console.error(errors)
    continue
  }

  try {
    if (descriptor.script || descriptor.scriptSetup) {
      compileScript(descriptor, { id: label })
    }

    if (descriptor.template) {
      const templateResult = compileTemplate({
        source: descriptor.template.content,
        filename,
        id: label,
      })

      if (templateResult.errors.length > 0) {
        throw new Error(templateResult.errors.join('\n'))
      }
    }

    descriptor.styles
      .filter(style => style.lang === 'scss')
      .forEach(style =>
        compileString(style.content, {
          loadPaths: [sourceRoot, join(sourceRoot, 'style')],
          url: pathToFileURL(filename),
        }),
      )

    console.log(`PASS ${label}`)
  } catch (error) {
    hasFailure = true
    console.error(`FAIL ${label}`)
    console.error(error)
  }
}

if (hasFailure) process.exit(1)
