import { isMockEnabled } from '@/mock/config'
import { mockUploadImage } from '@/mock/modules/media'
import { uploadFile } from '@/utils/request'

export function uploadImage(file) {
  if (isMockEnabled('media.upload')) {
    return mockUploadImage(file)
  }

  return uploadFile({
    url: '/media/images',
    filePath: file.tempFilePath,
    formData: {
      width: file.width || '',
      height: file.height || '',
    },
  })
}
