class StorageService {
  constructor(namespace = 'pets-me') {
    this.namespace = namespace
  }

  _getKey(key) {
    return `${this.namespace}:${key}`
  }

  /**
   * 写入带可选有效期的数据。
   * @param {string} key 业务键名
   * @param {*} value 可序列化数据
   * @param {number|null} ttl 有效期，单位毫秒
   */
  set(key, value, ttl = null) {
    const record = {
      value,
      createdAt: Date.now(),
      expireAt: ttl ? Date.now() + ttl : null,
    }

    uni.setStorageSync(this._getKey(key), record)
  }

  get(key, fallback = null) {
    const record = uni.getStorageSync(this._getKey(key))
    if (!record) return fallback

    if (record.expireAt && record.expireAt <= Date.now()) {
      this.remove(key)
      return fallback
    }

    return record.value ?? fallback
  }

  remove(key) {
    uni.removeStorageSync(this._getKey(key))
  }

  clear() {
    const prefix = `${this.namespace}:`
    const { keys = [] } = uni.getStorageInfoSync()

    keys
      .filter(key => key.startsWith(prefix))
      .forEach(key => uni.removeStorageSync(key))
  }

  clearExcept(keys = []) {
    const prefix = `${this.namespace}:`
    const protectedKeys = new Set(keys.map(key => this._getKey(key)))
    const { keys: storageKeys = [] } = uni.getStorageInfoSync()

    storageKeys
      .filter(
        key => key.startsWith(prefix) && !protectedKeys.has(key),
      )
      .forEach(key => uni.removeStorageSync(key))
  }
}

export default new StorageService()
