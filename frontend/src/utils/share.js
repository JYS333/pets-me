function safeDecode(value) {
  try {
    return decodeURIComponent(value)
  } catch {
    return value
  }
}

/**
 * 将 query 或小程序 scene 字符串转换为普通对象。
 * @param {string} query 例如 `id=1&source=share`
 * @returns {Record<string, string>}
 */
export function parseQueryString(query = '') {
  const normalizedQuery = String(query).replace(/^\?/, '')
  if (!normalizedQuery) return {}

  return normalizedQuery.split('&').reduce((result, pair) => {
    if (!pair) return result
    const separatorIndex = pair.indexOf('=')
    const rawKey = separatorIndex >= 0 ? pair.slice(0, separatorIndex) : pair
    const rawValue = separatorIndex >= 0 ? pair.slice(separatorIndex + 1) : ''
    const key = safeDecode(rawKey.replace(/\+/g, ' '))
    if (key) result[key] = safeDecode(rawValue.replace(/\+/g, ' '))
    return result
  }, {})
}

export function parseScene(scene = '') {
  return parseQueryString(safeDecode(String(scene)))
}

/**
 * 生成稳定的站内分享路径，自动忽略空值。
 */
export function createSharePath(path, params = {}) {
  const query = Object.entries(params)
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(
      ([key, value]) =>
        `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`,
    )
    .join('&')

  if (!query) return path
  return `${path}${path.includes('?') ? '&' : '?'}${query}`
}
