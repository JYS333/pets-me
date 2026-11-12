import { throwIfMockError, waitForMock } from '../helpers.js'

let mockMediaSequence = 0

export async function mockUploadImage(file) {
  await waitForMock()
  throwIfMockError('Mock 图片上传失败')

  mockMediaSequence += 1

  return {
    fileId: `mock-file-${Date.now()}-${mockMediaSequence}`,
    url: file.tempFilePath,
    width: file.width || 0,
    height: file.height || 0,
    mime: 'image/jpeg',
    size: file.size || 0,
    status: 'published',
  }
}
