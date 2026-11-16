import { uploadImage } from '@/service/media'

export async function resolveCoverImage(cover, existingPhotos = []) {
  if (!cover) return null
  if (cover.isExisting) {
    return {
      url: cover.tempFilePath,
      width: cover.width || 0,
      height: cover.height || 0,
      id:
        existingPhotos.find(
          photo => photo.url === cover.tempFilePath,
        )?.id || 'cover-photo',
    }
  }

  const uploaded = await uploadImage(cover)
  return {
    url: uploaded.url,
    width: uploaded.width,
    height: uploaded.height,
    id: uploaded.fileId || `cover-${Date.now()}`,
  }
}

export async function uploadImages(images) {
  const results = []
  for (const image of images) {
    const uploaded = await uploadImage(image)
    results.push({
      id: uploaded.fileId || `photo-${Date.now()}-${results.length}`,
      url: uploaded.url,
      width: uploaded.width,
      height: uploaded.height,
    })
  }
  return results
}
