export const DEFAULT_HOME_PAGE = '/pages/community/index'

export const STORAGE_KEYS = Object.freeze({
  TOKEN: 'token',
  TOKEN_EXPIRES_AT: 'token-expires-at',
  USER_PROFILE: 'user-profile',
  USER_SETTINGS: 'user-settings',
  THEME_PRESET: 'theme-preset',
  THEME_RUNTIME: 'theme-runtime',
})

export const APP_EVENTS = Object.freeze({
  AUTH_EXPIRED: 'auth:expired',
  AUTH_LOGIN_SUCCESS: 'auth:login-success',
  AUTH_LOGIN_FAILED: 'auth:login-failed',
  AUTH_LOGIN_CANCELLED: 'auth:login-cancelled',
  AUTH_SESSION_UPDATED: 'auth:session-updated',
  FEED_CHANGED: 'feed:changed',
  FEED_PUBLISHED: 'feed:published',
  PET_CHANGED: 'pet:changed',
  THEME_CHANGED: 'theme:changed',
})
