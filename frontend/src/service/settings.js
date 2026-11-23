import { isMockEnabled } from '@/mock/config'
import {
  mockFetchUserSettings,
  mockUpdateUserSettings,
} from '@/mock/modules/userSettings'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchUserSettings() {
  if (isMockEnabled('settings.detail')) return mockFetchUserSettings()

  return request({
    url: '/users/me/settings',
    method: 'GET',
    auth: true,
  }).then(unwrapApiResponse)
}

export function updateUserSettings(settings) {
  if (isMockEnabled('settings.save')) {
    return mockUpdateUserSettings(settings)
  }

  return request({
    url: '/users/me/settings',
    method: 'PATCH',
    data: settings,
    auth: true,
  }).then(unwrapApiResponse)
}
