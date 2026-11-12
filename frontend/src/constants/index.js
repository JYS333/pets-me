export const DEFAULT_HOME_PAGE = '/pages/community/index'

export const STORAGE_KEYS = Object.freeze({
  TOKEN: 'token',
  USER_PROFILE: 'user-profile',
})

export const APP_EVENTS = Object.freeze({
  AUTH_EXPIRED: 'auth:expired',
  AUTH_LOGIN_SUCCESS: 'auth:login-success',
  AUTH_LOGIN_FAILED: 'auth:login-failed',
  AUTH_LOGIN_CANCELLED: 'auth:login-cancelled',
  FEED_CHANGED: 'feed:changed',
  PET_CHANGED: 'pet:changed',
})
