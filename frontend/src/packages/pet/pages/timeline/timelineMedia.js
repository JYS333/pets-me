import { uploadImage } from '@/service/media'

/**
 * 保留已上传图片，仅上传本次新选择的本地图片。
 * @param {object[]} photoDrafts 编辑器图片草稿
 * @returns {Promise<string[]>} 图片地址
 */
export async function uploadTimelinePhotos(photoDrafts = []) {
  const photos = []
  for (const photo of photoDrafts) {
    if (photo.remoteUrl || photo.url) {
      photos.push(photo.fileId || photo.remoteUrl || photo.url)
      continue
    }
    const uploaded = await uploadImage(photo)
    photos.push(uploaded.fileId)
  }
  return photos
}
