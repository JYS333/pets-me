import { defineStore } from 'pinia'
import {
  DEFAULT_THEME_KEY,
  getThemeCssVariables,
  getThemePreset,
  isAvailableThemePresetKey,
} from '@/constants/themePresets'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import {
  fetchUserSettings,
  updateUserSettings,
} from '@/service/settings'
import storage from '@/utils/storage'

let remoteSyncPromise = null

function getInitialThemeKey() {
  const storedKey = storage.get(STORAGE_KEYS.THEME_PRESET, DEFAULT_THEME_KEY)
  return isAvailableThemePresetKey(storedKey)
    ? storedKey
    : DEFAULT_THEME_KEY
}

function persistNativeTheme(preset) {
  const payload = { ...preset.tokens }

  storage.set(STORAGE_KEYS.THEME_RUNTIME, payload)

  if (typeof getApp === 'function') {
    const app = getApp()
    if (app) {
      if (!app.globalData) app.globalData = {}
      app.globalData.__PETS_ME_ACTIVE_THEME__ = payload

      const eventStore = app.globalData.__PETS_ME_COMPOSE_PANEL_EVENT_BUS__
      const handlers = eventStore?.[APP_EVENTS.THEME_CHANGED]
      handlers?.slice().forEach(handler => handler(payload))
    }
  }

  uni.$emit(APP_EVENTS.THEME_CHANGED, payload)
  syncWindowChrome(payload)
}

function syncWindowChrome(tokens) {
  try {
    if (typeof uni.setNavigationBarColor === 'function') {
      uni.setNavigationBarColor({
        frontColor: tokens.statusBarText,
        backgroundColor: tokens.background,
      })
    }
    if (typeof uni.setBackgroundColor === 'function') {
      uni.setBackgroundColor({
        backgroundColor: tokens.background,
        backgroundColorTop: tokens.background,
        backgroundColorBottom: tokens.background,
      })
    }
  } catch {
    // 背景接口不影响主题本身，在非小程序环境失败时静默降级。
  }
}

export const useThemeStore = defineStore('theme', {
  state: () => ({
    themeKey: getInitialThemeKey(),
    syncError: '',
  }),
  getters: {
    activePreset: state => getThemePreset(state.themeKey),
    cssVariables() {
      return getThemeCssVariables(this.activePreset)
    },
    hexPair() {
      return this.activePreset.swatches.join('/')
    },
  },
  actions: {
    initialize() {
      persistNativeTheme(this.activePreset)
    },
    applyTheme(themeKey, { persist = true } = {}) {
      const nextThemeKey = isAvailableThemePresetKey(themeKey)
        ? themeKey
        : DEFAULT_THEME_KEY

      this.themeKey = nextThemeKey
      if (persist) {
        storage.set(STORAGE_KEYS.THEME_PRESET, nextThemeKey)
      }
      persistNativeTheme(this.activePreset)
    },
    async commitTheme(themeKey, { syncRemote = false } = {}) {
      const previousThemeKey = this.themeKey
      this.applyTheme(themeKey)

      if (!syncRemote) return this.activePreset

      try {
        const settings = await updateUserSettings({
          themeKey: this.themeKey,
        })
        if (isAvailableThemePresetKey(settings?.themeKey)) {
          this.applyTheme(settings.themeKey)
        }
        this.syncError = ''
        return this.activePreset
      } catch (error) {
        this.applyTheme(previousThemeKey)
        throw error
      }
    },
    async syncFromServer() {
      if (remoteSyncPromise) return remoteSyncPromise

      remoteSyncPromise = (async () => {
        try {
          const settings = await fetchUserSettings()
          this.syncError = ''

          if (isAvailableThemePresetKey(settings?.themeKey)) {
            this.applyTheme(settings.themeKey)
            return true
          }

          if (this.themeKey !== DEFAULT_THEME_KEY) {
            await updateUserSettings({ themeKey: this.themeKey })
          }
          return true
        } catch (error) {
          this.syncError = error?.message || '主题设置同步失败'
          return false
        } finally {
          remoteSyncPromise = null
        }
      })()

      return remoteSyncPromise
    },
  },
})
