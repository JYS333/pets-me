import {
  computed,
  onMounted,
  ref,
  watch,
} from 'vue'
import {
  onShareAppMessage,
  onShareTimeline,
  onShow,
} from '@dcloudio/uni-app'
import { DEFAULT_HOME_PAGE } from '@/constants'
import {
  DEFAULT_SHARE_IMAGE_URL,
  DEFAULT_SHARE_TITLE,
} from '@/constants/share'
import { fetchShareConfig } from '@/service/share'

const SHARE_MENUS = ['shareAppMessage', 'shareTimeline']

/**
 * 注册当前页面分享能力并按页面字段、接口配置、本地默认值依次取值。
 *
 * <p>业务页面可传 `getConfig` 按当前内容生成分享信息；固定页面可传 `apiKey`
 * 从后台读取默认配置。任一页面动态字段为空时继续向下回退，接口失败不影响分享。</p>
 *
 * @param {Function|object} options 旧版回调或完整分享配置
 * @param {Function|object} [options.getConfig] 页面动态配置
 * @param {string} [options.apiKey] 固定页面配置接口 key
 * @param {object} [options.defaultConfig] 本地默认配置
 * @param {boolean|Function|object} [options.isEnabled] 页面级分享开关
 * @returns {{isShareEnabled: import('vue').ComputedRef<boolean>, shareConfig: import('vue').ComputedRef<object>, isShareConfigLoading: import('vue').Ref<boolean>, refreshShareConfig: Function}}
 */
export function usePageShare(options) {
  const normalizedOptions = normalizeOptions(options)
  const remoteConfig = ref(null)
  const isShareConfigLoading = ref(false)
  let loadPromise = null
  let hasLoadedRemoteConfig = false

  const isShareEnabled = computed(() => {
    const pageConfig = readConfig(normalizedOptions.getConfig)
    const pageEnabled = readValue(
      Object.prototype.hasOwnProperty.call(normalizedOptions, 'isEnabled')
        ? normalizedOptions.isEnabled
        : pageConfig.enabled,
    )
    if (pageEnabled !== undefined && pageEnabled !== null) {
      return pageEnabled !== false
    }

    const optionEnabled = readValue(normalizedOptions.enabled)
    if (optionEnabled !== undefined && optionEnabled !== null) {
      return optionEnabled !== false
    }

    if (remoteConfig.value) {
      return remoteConfig.value.enabled !== false
    }

    const defaultConfig = readConfig(normalizedOptions.defaultConfig)
    return defaultConfig.enabled !== false
  })

  const shareConfig = computed(() =>
    createMessageShareConfig(normalizedOptions, remoteConfig.value),
  )

  async function refreshShareConfig() {
    if (!normalizedOptions.apiKey) return null
    if (loadPromise) return loadPromise

    isShareConfigLoading.value = true
    loadPromise = fetchShareConfig(normalizedOptions.apiKey)
      .then(config => {
        remoteConfig.value = config
        return config
      })
      .catch(() => {
        remoteConfig.value = null
        return null
      })
      .finally(() => {
        hasLoadedRemoteConfig = true
        isShareConfigLoading.value = false
        loadPromise = null
        syncShareMenu()
      })
    return loadPromise
  }

  function syncShareMenu() {
    if (isShareEnabled.value) {
      uni.showShareMenu?.({
        withShareTicket: true,
        menus: SHARE_MENUS,
      })
      return
    }
    uni.hideShareMenu?.({
      menus: SHARE_MENUS,
    })
  }

  onShareAppMessage(shareOptions => {
    const context = {
      mode: 'message',
      from: shareOptions?.from || '',
      webViewUrl: shareOptions?.webViewUrl || '',
    }
    return createMessageShareConfig({
      ...normalizedOptions,
      getConfig: () => readConfig(
        normalizedOptions.getConfig,
        context,
      ),
    }, remoteConfig.value)
  })

  onShareTimeline(() =>
    createTimelineShareConfig(normalizedOptions, remoteConfig.value),
  )

  watch(isShareEnabled, syncShareMenu, { flush: 'post' })

  onMounted(() => {
    syncShareMenu()
    refreshShareConfig()
  })

  onShow(() => {
    if (normalizedOptions.apiKey && !hasLoadedRemoteConfig) {
      refreshShareConfig()
      return
    }
    syncShareMenu()
  })

  return {
    isShareEnabled,
    shareConfig,
    isShareConfigLoading,
    refreshShareConfig,
  }
}

function normalizeOptions(options) {
  if (typeof options === 'function') {
    return {
      getConfig: options,
      defaultConfig: {},
    }
  }
  return {
    ...(options || {}),
    defaultConfig: options?.defaultConfig || {},
  }
}

function createMessageShareConfig(options, remoteConfig) {
  const pageConfig = readConfig(options.getConfig)
  const defaultConfig = readConfig(options.defaultConfig)
  const title = pickShareField(
    pageConfig,
    remoteConfig,
    defaultConfig,
    ['title'],
  ) || DEFAULT_SHARE_TITLE
  const link = pickShareField(
    pageConfig,
    remoteConfig,
    defaultConfig,
    ['link', 'path'],
  ) || DEFAULT_HOME_PAGE
  const imageUrl = pickShareField(
    pageConfig,
    remoteConfig,
    defaultConfig,
    ['imageUrl'],
  ) || DEFAULT_SHARE_IMAGE_URL

  const config = {
    title,
    path: link,
  }
  if (imageUrl) config.imageUrl = imageUrl
  return config
}

function createTimelineShareConfig(options, remoteConfig) {
  const messageConfig = createMessageShareConfig(options, remoteConfig)
  const separatorIndex = messageConfig.path.indexOf('?')
  const query = separatorIndex >= 0
    ? messageConfig.path.slice(separatorIndex + 1)
    : ''
  const config = {
    title: messageConfig.title,
    query,
  }
  if (messageConfig.imageUrl) config.imageUrl = messageConfig.imageUrl
  return config
}

function pickShareField(pageConfig, remoteConfig, defaultConfig, keys) {
  const sources = [pageConfig, remoteConfig, defaultConfig]
  for (const source of sources) {
    for (const key of keys) {
      if (hasShareValue(source?.[key])) return source[key]
    }
  }
  return ''
}

function readConfig(config, context) {
  const value = readValue(config, context)
  return value && typeof value === 'object' ? value : {}
}

function readValue(value, context) {
  if (typeof value === 'function') return value(context)
  if (value && typeof value === 'object' && 'value' in value) {
    return value.value
  }
  return value
}

function hasShareValue(value) {
  return value !== undefined && value !== null && String(value).trim() !== ''
}
