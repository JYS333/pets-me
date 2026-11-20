import request from '@/utils/request'
import { unwrapApiResponse } from './response'

/**
 * 按页面 key 获取固定分享配置。
 *
 * <p>接口不可用时由调用方继续使用本地默认配置，分享能力不因配置服务失败而中断。</p>
 *
 * @param {string} configKey 页面分享配置键
 * @returns {Promise<object|null>} 配置，不存在时返回 null
 */
export function fetchShareConfig(configKey) {
  const normalizedKey = String(configKey || '').trim()
  if (!normalizedKey) return Promise.resolve(null)

  return request({
    url: `/share-configs/${encodeURIComponent(normalizedKey)}`,
    method: 'GET',
    auth: false,
    handleAuthError: false,
  })
    .then(unwrapApiResponse)
    .then(config => {
      if (!config) return null
      return {
        enabled: config.enabled !== false,
        title: config.title || '',
        imageUrl: config.imageUrl || '',
        link: config.link || '',
      }
    })
}
