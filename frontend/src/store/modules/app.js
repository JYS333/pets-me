import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    launchOptions: null,
  }),
  actions: {
    setLaunchOptions(options) {
      this.launchOptions = options || null
    },
  },
})
