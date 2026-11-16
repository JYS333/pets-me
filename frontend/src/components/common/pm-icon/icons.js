const iconModules = import.meta.glob('../../../static/icons/*.svg', {
  eager: true,
  import: 'default',
  query: '?raw',
})

const iconSources = Object.freeze(
  Object.fromEntries(
    Object.entries(iconModules).map(([filePath, source]) => [
      getIconName(filePath),
      normalizeIconSource(source),
    ]),
  ),
)

const iconMaskUrls = Object.freeze(
  Object.fromEntries(
    Object.entries(iconSources).map(([name, source]) => [
      name,
      createMaskUrl(source),
    ]),
  ),
)

/**
 * 从 glob 路径提取文件名，作为稳定的图标语义名称。
 * @param {string} filePath SVG 文件路径
 * @returns {string} kebab-case 图标名称
 */
function getIconName(filePath) {
  return filePath.split('/').pop().replace(/\.svg$/i, '')
}

/**
 * 去掉 XML 声明、DOCTYPE 和设计工具生成的无用属性，降低小程序包体积并稳定 mask。
 * @param {unknown} source SVG 原始文本
 * @returns {string} 可稳定编码的 SVG 文本
 */
function normalizeIconSource(source) {
  return String(source || '')
    .replace(/<\?xml[\s\S]*?\?>/gi, '')
    .replace(/<!DOCTYPE[\s\S]*?>/gi, '')
    .replace(/\s(?:t|p-id|class|version)="[^"]*"/g, '')
    .replace(/\sxmlns:xlink="[^"]*"/g, '')
    .trim()
}

/**
 * 将单色 SVG 转为 CSS mask 数据地址，由 background-color 完成染色。
 * @param {string} source SVG 原始文本
 * @returns {string} 可用于 mask-image 的数据地址
 */
function createMaskUrl(source) {
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(source)}`
}

/**
 * @param {string} name 图标名称
 * @returns {string} 可用的 mask 数据地址，不存在时返回空字符串
 */
export function getIconMaskUrl(name) {
  return iconMaskUrls[name] || ''
}

/**
 * @param {string} name 图标名称
 * @returns {boolean} 图标资源是否存在
 */
export function hasIcon(name) {
  return Boolean(iconMaskUrls[name])
}

/**
 * 供图标资源检查脚本和开发调试读取。
 * @returns {string[]} 当前已登记的图标名称
 */
export function getIconNames() {
  return Object.keys(iconMaskUrls)
}
