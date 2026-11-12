import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '',
    profile: null,
  }),
  getters: {
    isLoggedIn: state => Boolean(state.token),
  },
  actions: {
    setToken(token) {
      this.token = token || ''
    },
    setProfile(profile) {
      this.profile = profile || null
    },
    clearSession() {
      this.token = ''
      this.profile = null
    },
  },
  persist: {
    key: 'pets-me-user',
    paths: ['token', 'profile'],
  },
})
