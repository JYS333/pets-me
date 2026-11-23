import { STORAGE_KEYS } from '../../constants/index.js'
import {
  getThemePreset,
  isAvailableThemePresetKey,
} from '../../constants/themePresets.js'
import storage from '../../utils/storage.js'
import { MockError, throwIfMockError, waitForMock } from '../helpers.js'

const EMPTY_SETTINGS = Object.freeze({
  themeKey: null,
  updatedAt: null,
})

function getStoredSettings() {
  return {
    ...EMPTY_SETTINGS,
    ...storage.get(STORAGE_KEYS.USER_SETTINGS, {}),
  }
}

export async function mockFetchUserSettings() {
  await waitForMock()
  throwIfMockError('Mock 用户设置加载失败')
  return getStoredSettings()
}

export async function mockUpdateUserSettings(payload = {}) {
  await waitForMock()
  throwIfMockError('Mock 用户设置保存失败')

  if (
    payload.themeKey !== undefined
    && !isAvailableThemePresetKey(payload.themeKey)
  ) {
    throw new MockError('主题配色不存在', {
      code: 'INVALID_THEME_PRESET',
    })
  }

  const current = getStoredSettings()
  const nextSettings = {
    ...current,
    ...(payload.themeKey !== undefined
      ? { themeKey: getThemePreset(payload.themeKey).key }
      : {}),
    updatedAt: new Date().toISOString(),
  }

  storage.set(STORAGE_KEYS.USER_SETTINGS, nextSettings)
  return nextSettings
}
