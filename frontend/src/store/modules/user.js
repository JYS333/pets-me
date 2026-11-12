import { defineStore } from 'pinia'
import { STORAGE_KEYS } from '@/constants'
import storage from '@/utils/storage'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: storage.get(STORAGE_KEYS.TOKEN, ''),
    profile: storage.get(STORAGE_KEYS.USER_PROFILE, null),
  }),
  getters: {
    isLoggedIn: state => Boolean(state.token),
  },
  actions: {
    setToken(token) {
      this.token = token || ''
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
      storage.remove(STORAGE_KEYS.TOKEN)
      storage.remove(STORAGE_KEYS.USER_PROFILE)
    },
  },
})
