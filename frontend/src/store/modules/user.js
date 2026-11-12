import { defineStore } from 'pinia'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import { isMockEnabled } from '@/mock/config'
import {
  loginWithWeChat,
  verifySession,
} from '@/service/auth'
import storage from '@/utils/storage'

const authWaiters = []

function resolveAuthWaiters(result) {
  while (authWaiters.length) {
    authWaiters.shift()(result)
  }
}

function requestWechatLoginCode() {
  return new Promise((resolve, reject) => {
    uni.login({
      provider: 'weixin',
      success: result => resolve(result.code),
      fail: reject,
    })
  })
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: storage.get(STORAGE_KEYS.TOKEN, ''),
    profile: storage.get(STORAGE_KEYS.USER_PROFILE, null),
    authStatus: storage.get(STORAGE_KEYS.TOKEN, '')
      ? 'unknown'
      : 'guest',
    loginVisible: false,
    loginLoading: false,
    loginError: '',
  }),
  getters: {
    isLoggedIn: state =>
      state.authStatus === 'authenticated' && Boolean(state.token),
    isGuest: state => state.authStatus === 'guest',
  },
  actions: {
    applySession(session) {
      this.token = session?.token || ''
      this.profile = session?.user || null
      this.authStatus = this.token ? 'authenticated' : 'guest'

      if (this.token) {
        storage.set(STORAGE_KEYS.TOKEN, this.token)
      } else {
        storage.remove(STORAGE_KEYS.TOKEN)
      }

      if (this.profile) {
        storage.set(STORAGE_KEYS.USER_PROFILE, this.profile)
      } else {
        storage.remove(STORAGE_KEYS.USER_PROFILE)
      }
    },
    setToken(token) {
      this.token = token || ''
      this.authStatus = this.token ? 'authenticated' : 'guest'
      if (this.token) {
        storage.set(STORAGE_KEYS.TOKEN, this.token)
      } else {
        storage.remove(STORAGE_KEYS.TOKEN)
      }
    },
    setProfile(profile) {
      this.profile = profile || null
      if (this.profile) {
        storage.set(STORAGE_KEYS.USER_PROFILE, this.profile)
      } else {
        storage.remove(STORAGE_KEYS.USER_PROFILE)
      }
    },
    clearSession() {
      this.token = ''
      this.profile = null
      this.authStatus = 'guest'
      this.loginLoading = false
      storage.remove(STORAGE_KEYS.TOKEN)
      storage.remove(STORAGE_KEYS.USER_PROFILE)
    },
    openLogin() {
      if (this.loginLoading) return
      this.loginError = ''
      this.loginVisible = true
    },
    closeLogin() {
      if (this.loginLoading) return
      this.loginVisible = false
      this.loginError = ''
      resolveAuthWaiters(false)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_CANCELLED)
    },
    async bootstrapSession() {
      const token = this.token || storage.get(STORAGE_KEYS.TOKEN, '')
      if (!token) {
        this.authStatus = 'guest'
        return false
      }

      this.token = token
      this.authStatus = 'unknown'

      try {
        const session = await verifySession(token)
        this.applySession(session)
        return true
      } catch {
        this.clearSession()
        return false
      }
    },
    async login() {
      if (this.loginLoading) return false

      this.loginLoading = true
      this.loginError = ''
      this.authStatus = 'authenticating'

      try {
        const code = isMockEnabled('auth.login')
          ? 'mock-wx-login-code'
          : await requestWechatLoginCode()
        const session = await loginWithWeChat(code)

        if (!session?.token) {
          throw new Error('登录响应缺少 Token')
        }

        this.applySession(session)
        this.loginVisible = false
        this.loginLoading = false
        resolveAuthWaiters(true)
        uni.$emit(APP_EVENTS.AUTH_LOGIN_SUCCESS)
        return true
      } catch (error) {
        this.authStatus = 'guest'
        this.loginLoading = false
        this.loginError = error?.message || '登录失败，请重试'
        resolveAuthWaiters(false)
        uni.$showToast(this.loginError)
        uni.$emit(APP_EVENTS.AUTH_LOGIN_FAILED)
        return false
      }
    },
    logout() {
      this.clearSession()
      this.loginVisible = false
      this.loginError = ''
    },
    async waitForAuthentication() {
      if (this.isLoggedIn) return true
      if (this.authStatus === 'unknown') {
        await this.bootstrapSession()
        if (this.isLoggedIn) return true
      }

      return new Promise(resolve => {
        authWaiters.push(resolve)
        this.openLogin()
      })
    },
  },
})
