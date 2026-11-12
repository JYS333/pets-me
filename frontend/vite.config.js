import { resolve } from 'node:path'
import { defineConfig, loadEnv } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

/**
 * 生成可注入小程序代码的编译期配置。
 * 页面和工具模块不直接读取 process.env，便于统一约束环境字段。
 */
function createAppConfig(mode) {
  const env = loadEnv(mode, process.cwd(), '')

  return {
    env: mode,
    appId: env.VITE_APP_ID || '',
    appName: env.VITE_APP_NAME || 'Pets Me',
    apiBaseUrl: env.VITE_API_BASE_URL || '',
    requestTimeout: Number(env.VITE_REQUEST_TIMEOUT) || 15000,
  }
}

export default defineConfig(({ mode }) => ({
  plugins: [uni()],
  define: {
    __APP_CONFIG__: JSON.stringify(createAppConfig(mode)),
  },
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
}))
