import { defineStore } from 'pinia'
import { APP_EVENTS, STORAGE_KEYS } from '@/constants'
import { registerUser } from '@/service/auth'
import {
  clearAuthSession,
  ensureAuthSession,
  getStoredAuthSession,
  refreshAuthSession,
} from '@/utils/authSession'
import storage from '@/utils/storage'

const authWaiters = []

function resolveAuthWaiters(result) {
  while (authWaiters.length) {
    authWaiters.shift()(result)
  }
}

function resolveAuthStatus(session) {
  if (!session?.token || !session?.user) return 'guest'
  if (session.user.accountStatus === 'disabled') return 'disabled'
  if (session.user.registrationStatus === 'registered') return 'authenticated'
  return 'registration_required'
}

export const useUserStore = defineStore('user', {
  state: () => {
    const session = getStoredAuthSession()

    return {
      token: session.token,
      tokenExpiresAt: session.expiresAt,
      profile: session.user,
      phoneBound: Boolean(session.user?.phoneBound),
      authStatus: session.token ? 'unknown' : 'guest',
      loginVisible: false,
      loginLoading: false,
      registrationVisible: false,
      registrationLoading: false,
    }
  },
  getters: {
    isLoggedIn: state =>
      state.authStatus === 'authenticated'
      && Boolean(state.token)
      && state.profile?.registrationStatus === 'registered'
      && state.profile?.accountStatus === 'active',
    isGuest: state => state.authStatus === 'guest',
    isRegistrationPending: state =>
      Boolean(state.token)
      && state.profile?.registrationStatus === 'unregistered'
      && state.authStatus === 'registration_required',
  },
  actions: {
    applySession(session) {
      this.token = session?.token || ''
      this.tokenExpiresAt = Number(session?.expiresAt) || 0
      this.profile = session?.user || null
      this.phoneBound = Boolean(this.profile?.phoneBound)
      this.authStatus = resolveAuthStatus(session)

      if (this.token) {
        storage.set(STORAGE_KEYS.TOKEN, this.token)
      } else {
        storage.remove(STORAGE_KEYS.TOKEN)
      }

      if (this.tokenExpiresAt) {
        storage.set(STORAGE_KEYS.TOKEN_EXPIRES_AT, this.tokenExpiresAt)
      } else {
        storage.remove(STORAGE_KEYS.TOKEN_EXPIRES_AT)
      }

      if (this.profile) {
        storage.set(STORAGE_KEYS.USER_PROFILE, this.profile)
      } else {
        storage.remove(STORAGE_KEYS.USER_PROFILE)
      }
    },
    setProfile(profile) {
      const nextProfile = profile || null
      this.profile = nextProfile
      this.phoneBound = Boolean(nextProfile?.phoneBound)
      this.authStatus = resolveAuthStatus({
        token: this.token,
        user: nextProfile,
      })

      if (nextProfile) {
        storage.set(STORAGE_KEYS.USER_PROFILE, nextProfile)
      } else {
        storage.remove(STORAGE_KEYS.USER_PROFILE)
      }
    },
    clearSession() {
      this.token = ''
      this.tokenExpiresAt = 0
      this.profile = null
      this.phoneBound = false
      this.authStatus = 'guest'
      this.loginLoading = false
      this.registrationVisible = false
      this.registrationLoading = false
      clearAuthSession()
    },
    openLogin() {
      if (this.loginLoading) return
      if (this.isRegistrationPending) {
        this.openRegistration()
        return
      }
      this.loginVisible = true
    },
    closeLogin() {
      if (this.loginLoading) return
      this.loginVisible = false
      resolveAuthWaiters(false)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_CANCELLED)
    },
    openRegistration() {
      if (this.registrationLoading) return
      this.registrationVisible = true
    },
    closeRegistration() {
      if (this.registrationLoading) return
      this.registrationVisible = false
      this.clearSession()
      resolveAuthWaiters(false)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_CANCELLED)
    },
    finishAuthentication() {
      this.registrationVisible = false
      resolveAuthWaiters(true)
      uni.$emit(APP_EVENTS.AUTH_LOGIN_SUCCESS)
    },
    async bootstrapSession() {
      const stored = getStoredAuthSession()
      if (!stored.token) {
        this.authStatus = 'guest'
        return false
      }

      this.authStatus = 'unknown'

      try {
        const session = await ensureAuthSession()
        this.applySession(session)
        if (this.authStatus === 'disabled') {
          this.clearSession()
          uni.$showToast('账号已被禁用')
          return false
        }
        if (this.isRegistrationPending) {
          this.openRegistration()
          return false
        }
        return this.isLoggedIn
      } catch {
        this.clearSession()
        return false
      }
    },
    async login() {
      if (this.loginLoading) return false

      this.loginLoading = true
      this.authStatus = 'authenticating'

      try {
        const session = await refreshAuthSession()
        this.applySession(session)
        if (this.authStatus === 'disabled') {
          throw new Error('账号已被禁用')
        }
        this.loginVisible = false
        this.loginLoading = false

        if (this.isRegistrationPending) {
          this.openRegistration()
          return true
        }

        this.finishAuthentication()
        return true
      } catch (error) {
        this.clearSession()
        resolveAuthWaiters(false)
        uni.$showToast(error?.message || '登录失败，请重试')
        uni.$emit(APP_EVENTS.AUTH_LOGIN_FAILED)
        return false
      }
    },
    async register(payload) {
      if (this.registrationLoading) return false

      this.registrationLoading = true

      try {
        const user = await registerUser(payload)
        const session = getStoredAuthSession()
        this.applySession({
          token: session.token,
          expiresAt: session.expiresAt,
          user,
        })
        this.registrationLoading = false
        this.finishAuthentication()
        return true
      } catch (error) {
        uni.$showToast(error?.message || '注册失败，请重试')
        return false
      } finally {
        this.registrationLoading = false
      }
    },
    async waitForAuthentication() {
      if (this.isLoggedIn) return true
      if (this.authStatus === 'unknown') {
        await this.bootstrapSession()
        if (this.isLoggedIn) return true
      }

      return new Promise(resolve => {
        authWaiters.push(resolve)
        if (this.isRegistrationPending) {
          this.openRegistration()
        } else {
          this.openLogin()
        }
      })
    },
  },
})
