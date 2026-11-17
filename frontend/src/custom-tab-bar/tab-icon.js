var ICON_DATA_URL_CACHE = {}
var BASE64_CHARACTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/'

function encodeBase64(source) {
  var output = ''

  for (var index = 0; index < source.length; index += 3) {
    var firstByte = source.charCodeAt(index)
    var secondByte = index + 1 < source.length ? source.charCodeAt(index + 1) : -1
    var thirdByte = index + 2 < source.length ? source.charCodeAt(index + 2) : -1

    output += BASE64_CHARACTERS.charAt(firstByte >> 2)
    output += BASE64_CHARACTERS.charAt(
      ((firstByte & 3) << 4) | (secondByte < 0 ? 0 : secondByte >> 4),
    )
    output += secondByte < 0
      ? '='
      : BASE64_CHARACTERS.charAt(
        ((secondByte & 15) << 2) | (thirdByte < 0 ? 0 : thirdByte >> 6),
      )
    output += thirdByte < 0 ? '=' : BASE64_CHARACTERS.charAt(thirdByte & 63)
  }

  return output
}

function applyPaintColor(source, color) {
  if (!color) return source

  return source.replace(/(fill|stroke)=(['"])(.*?)\2/gi, (match, name, quote, value) => {
    var normalizedValue = String(value || '').trim().toLowerCase()
    if (normalizedValue === 'none' || normalizedValue.indexOf('url(') === 0) return match
    return `${name}=${quote}${color}${quote}`
  })
}

/**
 * 原生 TabBar 的 image 无法继承文字颜色，读取单色 SVG 并注入目标色后转成 Data URL。
 * @param {string} filePath 包内 SVG 路径
 * @param {string} color 目标填充与描边色
 * @returns {string} 可用于 image src 的 Data URL
 */
function loadIconDataUrl(filePath, color) {
  var cacheKey = `${filePath}|${color}`
  if (ICON_DATA_URL_CACHE[cacheKey] !== undefined) return ICON_DATA_URL_CACHE[cacheKey]

  var dataUrl = ''

  try {
    var fileSystemManager = typeof wx !== 'undefined' &&
      typeof wx.getFileSystemManager === 'function'
      ? wx.getFileSystemManager()
      : null
    if (!fileSystemManager) throw new Error('当前运行环境不支持读取包内文件')

    var source = fileSystemManager.readFileSync(filePath, 'utf-8')
    if (source) {
      dataUrl = `data:image/svg+xml;base64,${encodeBase64(
        applyPaintColor(String(source), color),
      )}`
    }
  } catch (error) {
    console.warn(`[custom-tab-bar] 读取图标失败：${filePath}`, error)
  }

  ICON_DATA_URL_CACHE[cacheKey] = dataUrl
  return dataUrl
}

module.exports = {
  loadIconDataUrl,
}
