import { createSSRApp } from 'vue'
import App from './App.vue'
import store from './store'
import { installNativeExtensions } from './extend/native'
import { installRouter } from './extend/router'

installNativeExtensions()
installRouter()

export function createApp() {
  const app = createSSRApp(App)
  app.use(store)

  return { app }
}
