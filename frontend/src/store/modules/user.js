import { defineStore } from 'pinia'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import { isMockEnabled } from '@/mock/config'
import {
  authorizeWechatPhone,
  authorizeWechatPhoneManually,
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
    phoneBound: false,
    authStatus: storage.get(STORAGE_KEYS.TOKEN, '')
      ? 'unknown'
      : 'guest',
    loginVisible: false,
    loginLoading: false,
    loginError: '',
    phoneAuthVisible: false,
    phoneAuthLoading: false,
    phoneAuthError: '',
  }),
  getters: {
    isLoggedIn: state =>
      state.authStatus === 'authenticated'
      && Boolean(state.token)
      && state.phoneBound,
    isGuest: state => state.authStatus === 'guest',
    isPhoneVerificationPending: state =>
      Boolean(state.token)
      && !state.phoneBound
      && state.authStatus === 'phone_required',
  },
  actions: {
    applySession(session) {
      this.token = session?.token || ''
      this.profile = session?.user || null
      this.phoneBound = Boolean(session?.phoneBound)
      this.authStatus = !this.token
        ? 'guest'
        : this.phoneBound
          ? 'authenticated'
          : 'phone_required'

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
      this.authStatus = !this.token
        ? 'guest'
        : this.phoneBound
          ? 'authenticated'
          : 'phone_required'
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
      this.phoneBound = false
      this.authStatus = 'guest'
      this.loginLoading = false
      this.phoneAuthVisible = false
      this.phoneAuthLoading = false
      this.phoneAuthError = ''
      storage.remove(STORAGE_KEYS.TOKEN)
      storage.remove(STORAGE_KEYS.USER_PROFILE)
    },
    openLogin() {
      if (this.loginLoading) return
      if (this.isPhoneVerificationPending) {
        this.openPhoneVerification()
        return
      }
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
    openPhoneVerification() {
      if (this.phoneAuthLoading) return
      this.phoneAuthError = ''
      this.phoneAuthVisible = true
    },
    closePhoneVerification() {
      if (this.phoneAuthLoading) return
      this.phoneAuthVisible = false
      this.phoneAuthError = ''
      this.clearSession()
      resolveAuthWaiters(false)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_CANCELLED)
    },
    finishPhoneVerification(result) {
      if (!result?.phoneBound) {
        throw new Error('手机号验证未完成')
      }

      this.phoneBound = true
      this.authStatus = 'authenticated'
      this.phoneAuthVisible = false
      this.phoneAuthError = ''
      resolveAuthWaiters(true)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_SUCCESS)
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
        if (!this.phoneBound) {
          this.openPhoneVerification()
          return false
        }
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
        this.loginLoading = false
        this.loginVisible = false
        if (!this.phoneBound) {
          this.openPhoneVerification()
          return true
        }

        resolveAuthWaiters(true)
        uni.$emit(APP_EVENTS.AUTH_LOGIN_SUCCESS)
        return true
      } catch (error) {
        this.clearSession()
        this.loginError = error?.message || '登录失败，请重试'
        resolveAuthWaiters(false)
        uni.$showToast(this.loginError)
        uni.$emit(APP_EVENTS.AUTH_LOGIN_FAILED)
        return false
      }
    },
    async authorizePhone(code) {
      if (this.phoneAuthLoading) return false

      this.phoneAuthLoading = true
      this.phoneAuthError = ''

      try {
        const result = await authorizeWechatPhone(code)
        this.finishPhoneVerification(result)
        return true
      } catch (error) {
        this.phoneAuthError = error?.message || '手机号认证失败，请重试'
        return false
      } finally {
        this.phoneAuthLoading = false
      }
    },
    async authorizePhoneManually(phone) {
      if (this.phoneAuthLoading) return false

      this.phoneAuthLoading = true
      this.phoneAuthError = ''

      try {
        const result = await authorizeWechatPhoneManually(phone)
        this.finishPhoneVerification(result)
        return true
      } catch (error) {
        this.phoneAuthError = error?.message || '手机号验证失败，请重试'
        return false
      } finally {
        this.phoneAuthLoading = false
      }
    },
    setPhoneAuthError(message) {
      this.phoneAuthError = message || ''
    },
    async waitForAuthentication() {
      if (this.isLoggedIn) return true
      if (this.authStatus === 'unknown') {
        await this.bootstrapSession()
        if (this.isLoggedIn) return true
      }

      return new Promise(resolve => {
        authWaiters.push(resolve)
        if (this.isPhoneVerificationPending) {
          this.openPhoneVerification()
        } else {
          this.openLogin()
        }
      })
    },
  },
})
