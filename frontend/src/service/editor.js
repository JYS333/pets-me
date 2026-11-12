import { isMockEnabled } from '@/mock/config'
import {
  mockFetchEditorManifest,
  mockSaveAvatarConfig,
} from '@/mock/modules/editor'
import request from '@/utils/request'

export function fetchEditorManifest() {
  if (isMockEnabled('editor.manifest')) return mockFetchEditorManifest()
  return request({ url: '/avatar/manifest', method: 'GET', auth: false })
}

export function saveAvatarConfig(petId, config) {
  if (isMockEnabled('editor.save')) {
    return mockSaveAvatarConfig(petId, config)
  }
  return request({
    url: `/pets/${petId}/avatar`,
    method: 'POST',
    data: config,
  })
}
