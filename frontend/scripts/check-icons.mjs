import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'

const projectRoot = fileURLToPath(new URL('..', import.meta.url))
const iconDirectory = join(projectRoot, 'src/static/icons')
const sourceDirectory = join(projectRoot, 'src')
const iconNamePattern = /^[a-z0-9]+(?:-[a-z0-9]+)*\.svg$/
const errors = []
const iconFiles = readdirSync(iconDirectory, { withFileTypes: true })
  .filter(entry => entry.isFile() && entry.name.endsWith('.svg'))
  .map(entry => entry.name)
  .sort()
const iconNames = new Set(iconFiles.map(name => name.replace(/\.svg$/, '')))

for (const fileName of iconFiles) {
  const filePath = join(iconDirectory, fileName)

  if (!iconNamePattern.test(fileName)) {
    errors.push(`${relative(projectRoot, filePath)} 不是 kebab-case 文件名`)
    continue
  }

  const source = readFileSync(filePath, 'utf8')
  if (!/<svg\b/i.test(source)) {
    errors.push(`${relative(projectRoot, filePath)} 缺少 svg 根节点`)
  }
  const viewBoxMatch = source.match(
    /\bviewBox\s*=\s*["']\s*([\d.]+)\s+([\d.]+)\s+([\d.]+)\s+([\d.]+)\s*["']/i,
  )
  if (
    !viewBoxMatch ||
    Number(viewBoxMatch[3]) <= 0 ||
    Number(viewBoxMatch[4]) <= 0
  ) {
    errors.push(`${relative(projectRoot, filePath)} 缺少有效 viewBox`)
  }
  if (/<(?:script|image|foreignObject)\b/i.test(source)) {
    errors.push(`${relative(projectRoot, filePath)} 包含不允许的嵌入内容`)
  }
  const sourceWithoutNamespaces = source
    .replace(/<!DOCTYPE[\s\S]*?>/gi, '')
    .replace(/\sxmlns(?::[\w-]+)?\s*=\s*["'][^"']+["']/gi, '')
  if (/https?:\/\//i.test(sourceWithoutNamespaces)) {
    errors.push(`${relative(projectRoot, filePath)} 包含外部资源地址`)
  }
}

const referencedIconNames = new Set()
for (const filePath of walk(sourceDirectory)) {
  const source = readFileSync(filePath, 'utf8')
  const iconTags = source.match(/<pm-icon\b[^>]*>/g) || []

  for (const iconTag of iconTags) {
    const nameMatch = iconTag.match(/(?<!:)name="([^"]+)"/)
    if (!nameMatch) continue

    referencedIconNames.add(nameMatch[1])
    if (!iconNames.has(nameMatch[1])) {
      errors.push(
        `${relative(projectRoot, filePath)} 引用了不存在的图标 ${nameMatch[1]}`,
      )
    }
  }

  for (const match of source.matchAll(/\/static\/icons\/([a-z0-9-]+\.svg)/g)) {
    const iconName = match[1].replace(/\.svg$/, '')
    referencedIconNames.add(iconName)
    if (!iconNames.has(iconName)) {
      errors.push(
        `${relative(projectRoot, filePath)} 引用了不存在的图标 ${match[1]}`,
      )
    }
  }
}

if (iconFiles.length === 0) {
  console.warn('icons: src/static/icons 尚无 SVG 文件，等待公共图标资源导入')
}

if (errors.length > 0) {
  console.error(errors.join('\n'))
  process.exit(1)
}

const unusedIconNames = [...iconNames].filter(
  name => !referencedIconNames.has(name),
)
console.log(
  `icons: ${iconFiles.length} valid files, ${referencedIconNames.size} referenced, ${unusedIconNames.length} reserved`,
)

/**
 * 递归读取源码目录中的文本文件，避免扫描构建产物。
 * @param {string} directory 待扫描目录
 * @returns {string[]} 可读取的源码文件路径
 */
function walk(directory) {
  return readdirSync(directory).flatMap(entryName => {
    const entryPath = join(directory, entryName)
    const stat = statSync(entryPath)
    if (stat.isDirectory()) return walk(entryPath)
    return /\.(?:vue|js|json|wxml)$/.test(entryName) ? [entryPath] : []
  })
}
