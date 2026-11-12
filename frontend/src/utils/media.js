const DEFAULT_MAX_EDGE = 1920
const DEFAULT_MAX_SIZE = 500 * 1024
const DEFAULT_QUALITY = 80

export async function chooseImages(options = {}) {
  const {
    count = 9,
    sourceType = ['album', 'camera'],
  } = options

  const result = await new Promise((resolve, reject) => {
    uni.chooseMedia({
      count,
      mediaType: ['image'],
      sourceType,
      success: resolve,
      fail: reject,
    })
  })

  const files = result.tempFiles || []

  return files.map(file => ({
    tempFilePath: file.tempFilePath,
    size: file.size || 0,
    width: file.width || 0,
    height: file.height || 0,
    fileType: file.fileType || 'image/jpeg',
  }))
}

export function getImageInfo(src) {
  return new Promise((resolve, reject) => {
    uni.getImageInfo({
      src,
      success: resolve,
      fail: reject,
    })
  })
}

function getFileSize(path) {
  return new Promise(resolve => {
    uni.getFileInfo({
      filePath: path,
      success: result => resolve(result.size || 0),
      fail: () => resolve(0),
    })
  })
}

function compressByCanvas(src, width, height, maxEdge, quality) {
  if (typeof wx === 'undefined' || !wx.createOffscreenCanvas) {
    return Promise.resolve('')
  }

  return new Promise(resolve => {
    try {
      const canvas = wx.createOffscreenCanvas({
        type: '2d',
        width,
        height,
      })
      const image = canvas.createImage()

      image.onload = () => {
        canvas.width = width
        canvas.height = height
        const context = canvas.getContext('2d')
        context.drawImage(image, 0, 0, width, height)

        wx.canvasToTempFilePath({
          canvas,
          x: 0,
          y: 0,
          width,
          height,
          destWidth: width,
          destHeight: height,
          fileType: 'jpg',
          quality: quality / 100,
          success: result => resolve(result.tempFilePath),
          fail: () => resolve(''),
        })
      }
      image.onerror = () => resolve('')
      image.src = src
    } catch {
      resolve('')
    }
  })
}

export async function compressImage(
  file,
  options = {},
) {
  const {
    maxEdge = DEFAULT_MAX_EDGE,
    maxSize = DEFAULT_MAX_SIZE,
    quality = DEFAULT_QUALITY,
  } = options

  const sourcePath = file.tempFilePath || file
  const info = await getImageInfo(sourcePath)
  const longestEdge = Math.max(info.width, info.height)
  const scale = Math.min(1, maxEdge / longestEdge)
  const targetWidth = Math.max(1, Math.round(info.width * scale))
  const targetHeight = Math.max(1, Math.round(info.height * scale))

  let compressedPath = await compressByCanvas(
    sourcePath,
    targetWidth,
    targetHeight,
    maxEdge,
    quality,
  )

  if (!compressedPath) {
    const result = await new Promise((resolve, reject) => {
      uni.compressImage({
        src: sourcePath,
        quality,
        success: resolve,
        fail: reject,
      })
    })
    compressedPath = result.tempFilePath
  }

  const size = await getFileSize(compressedPath)
  if (size && size > maxSize) {
    throw new Error('图片压缩后仍超过 500KB，请更换图片')
  }

  return {
    tempFilePath: compressedPath,
    width: targetWidth,
    height: targetHeight,
    size,
    fileType: 'image/jpeg',
  }
}

export async function prepareImages(files, options = {}) {
  const limit = options.count || 9
  return Promise.all(files.slice(0, limit).map(file => compressImage(file, options)))
}
