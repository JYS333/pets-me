const injectedConfig = typeof __APP_CONFIG__ === 'undefined' ? {} : __APP_CONFIG__

const Config = Object.freeze({
  env: injectedConfig.env || 'development',
  appId: injectedConfig.appId || 'wx1913441095e6ca44',
  appName: injectedConfig.appName || 'Pets Me',
  apiBaseUrl: injectedConfig.apiBaseUrl || '',
  requestTimeout: injectedConfig.requestTimeout || 15000,
  get isDevelopment() {
    return this.env === 'development'
  },
})

export default Config
