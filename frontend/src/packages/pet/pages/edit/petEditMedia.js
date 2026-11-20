import { uploadImage } from '@/service/media'
import { createDefaultWall } from '@/components/business/pet-photo-wall/layouts'

export async function resolveCoverImage(cover, existingPhotos = []) {
  if (!cover) return null
  if (cover.isExisting) {
    const photo = existingPhotos.find(
      item => item.url === cover.tempFilePath,
    )
    return {
      url: cover.tempFilePath,
      width: cover.width || 0,
      height: cover.height || 0,
      id: photo?.id || 'cover-photo',
      fileId: photo?.fileId || '',
    }
  }

  const uploaded = await uploadImage(cover)
  return {
    url: uploaded.url,
    width: uploaded.width,
    height: uploaded.height,
    id: uploaded.fileId || `cover-${Date.now()}`,
    fileId: uploaded.fileId || '',
  }
}

export async function uploadImages(images) {
  const results = []
  for (const image of images) {
    const uploaded = await uploadImage(image)
    results.push({
      id: uploaded.fileId || `photo-${Date.now()}-${results.length}`,
      fileId: uploaded.fileId || '',
      url: uploaded.url,
      width: uploaded.width,
      height: uploaded.height,
    })
  }
  return results
}

export function buildPetPhotoPayload({
  cover,
  existingPhotos = [],
  uploadedPhotos = [],
}) {
  const photoByUrl = new Map(
    [...existingPhotos, ...uploadedPhotos].map(photo => [
      photo.url,
      photo,
    ]),
  )
  if (cover?.url && !photoByUrl.has(cover.url)) {
    photoByUrl.set(cover.url, cover)
  }

  const coverPhoto = cover?.url ? photoByUrl.get(cover.url) : null
  return {
    avatarFileId: coverPhoto?.fileId || '',
    photos: [
      ...(coverPhoto ? [coverPhoto] : []),
      ...[...photoByUrl.values()].filter(
        photo => !cover?.url || photo.url !== cover.url,
      ),
    ],
  }
}

export function buildDefaultPetWall(photos = []) {
  return createDefaultWall(
    photos.map(photo => ({
      id: photo.fileId || photo.id,
    })),
  )
}
