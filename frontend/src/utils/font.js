const ASSET_PREFIX =
  'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/prd/Cg/Upload/file'

export const PROJECT_FONTS = Object.freeze([
  {
    family: 'Century Gothic',
    url: `${ASSET_PREFIX}/20250212/20250212163050192.ttf`,
  },
  {
    family: 'Century Gothic Bold',
    url: `${ASSET_PREFIX}/20250212/20250212163134386.ttf`,
  },
  {
    family: 'HYLingXinJ',
    url: `${ASSET_PREFIX}/20250212/20250212163234827.ttf`,
  },
])

const fontLoadTasks = new Map()

function loadFontFace(family, source) {
  return new Promise(resolve => {
    uni.loadFontFace({
      family,
      global: true,
      source: `url("${source}")`,
      scopes: ['webview', 'native'],
      complete: resolve,
    })
  })
}

function downloadFont(url) {
  return new Promise((resolve, reject) => {
    uni.downloadFile({
      url,
      success: result => {
        if (result.statusCode && result.statusCode !== 200) {
          reject(new Error(`字体下载失败：${result.statusCode}`))
          return
        }
        resolve(result.tempFilePath)
      },
      fail: reject,
    })
  })
}

async function saveFontToCache(url) {
  const fileSystem = uni.getFileSystemManager?.()
  const userDataPath =
    typeof wx !== 'undefined' && wx.env?.USER_DATA_PATH
      ? wx.env.USER_DATA_PATH
      : ''

  if (
    !fileSystem?.mkdir ||
    !fileSystem?.saveFile ||
    !userDataPath
  ) {
    return ''
  }

  const cacheDirectory = `${userDataPath}/fonts`
  const filename = url.split('/').pop()?.split('?')[0]
  if (!filename) return ''

  const cachedPath = `${cacheDirectory}/${filename}`

  try {
    await new Promise((resolve, reject) => {
      fileSystem.mkdir({
        dirPath: cacheDirectory,
        recursive: true,
        success: resolve,
        fail: reject,
      })
    })

    const exists = await new Promise(resolve => {
      fileSystem.access({
        path: cachedPath,
        success: () => resolve(true),
        fail: () => resolve(false),
      })
    })

    if (exists) return cachedPath

    const tempPath = await downloadFont(url)
    const result = await new Promise((resolve, reject) => {
      fileSystem.saveFile({
        tempFilePath: tempPath,
        filePath: cachedPath,
        success: resolve,
        fail: reject,
      })
    })

    return result.savedFilePath || cachedPath
  } catch {
    return ''
  }
}

async function loadSingleFont(font) {
  const cachedPath = await saveFontToCache(font.url)
  const result = await loadFontFace(font.family, cachedPath || font.url)

  if (result.status === 'ok' || result.status === 'loaded') {
    return { ...font, loaded: true }
  }

  if (cachedPath) {
    const retryResult = await loadFontFace(font.family, font.url)
    return {
      ...font,
      loaded: retryResult.status === 'ok' || retryResult.status === 'loaded',
    }
  }

  return { ...font, loaded: false }
}

export function loadProjectFont(font) {
  if (!font?.family || !font?.url) {
    return Promise.reject(new Error('字体名称和地址不能为空'))
  }

  if (!fontLoadTasks.has(font.family)) {
    fontLoadTasks.set(font.family, loadSingleFont(font))
  }

  return fontLoadTasks.get(font.family)
}

export function loadProjectFonts() {
  return Promise.allSettled(PROJECT_FONTS.map(loadProjectFont))
}
