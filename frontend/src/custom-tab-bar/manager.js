var TABBAR_STATE_KEY = '__PETS_ME_CUSTOM_TABBAR_STATE__'
var SWITCH_TIMEOUT_MS = 1600
var localState = {
  selectedIndex: null,
  pendingSwitch: null,
}

function createState() {
  return {
    selectedIndex: null,
    pendingSwitch: null,
  }
}

function isTabIndex(index) {
  return Number.isInteger(index) && index >= 0
}

function clearExpiredSwitch(state) {
  if (
    state.pendingSwitch &&
    Date.now() - state.pendingSwitch.startedAt >= SWITCH_TIMEOUT_MS
  ) {
    state.pendingSwitch = null
  }
}

function getTabbarState() {
  if (typeof getApp !== 'function') return localState

  var app = getApp()
  if (!app) return localState
  if (!app.globalData) app.globalData = {}
  if (!app.globalData[TABBAR_STATE_KEY]) {
    app.globalData[TABBAR_STATE_KEY] = createState()
  }

  return app.globalData[TABBAR_STATE_KEY]
}

module.exports = {
  /**
   * 读取跨 TabBar 实例共享的当前快照。
   * @returns {{selectedIndex: number|null, pendingSwitch: Object|null}} 当前状态快照
   */
  getSnapshot: function() {
    var state = getTabbarState()
    clearExpiredSwitch(state)

    return {
      selectedIndex: state.selectedIndex,
      pendingSwitch: state.pendingSwitch
        ? {
            fromIndex: state.pendingSwitch.fromIndex,
            toIndex: state.pendingSwitch.toIndex,
          }
        : null,
    }
  },

  /**
   * 开始一次 Tab 切换事务。目标态立即成为唯一共享选中态，起点只用于动效。
   * @param {number} fromIndex 切换前的 Tab 索引
   * @param {number} toIndex 目标 Tab 索引
   * @returns {boolean} 是否成功开始
   */
  beginSwitch: function(fromIndex, toIndex) {
    var state = getTabbarState()
    clearExpiredSwitch(state)
    if (
      state.pendingSwitch ||
      !isTabIndex(fromIndex) ||
      !isTabIndex(toIndex) ||
      fromIndex === toIndex
    ) {
      return false
    }

    state.selectedIndex = toIndex
    state.pendingSwitch = {
      fromIndex: fromIndex,
      toIndex: toIndex,
      startedAt: Date.now(),
    }
    return true
  },

  /**
   * 取消指定目标事务；只允许取消当前待处理切换，避免迟到失败回调覆盖新事务。
   * @param {number} toIndex 预期目标 Tab 索引
   * @returns {boolean} 是否实际取消
   */
  cancelSwitch: function(toIndex) {
    var state = getTabbarState()
    if (!state.pendingSwitch || state.pendingSwitch.toIndex !== toIndex) {
      return false
    }

    state.selectedIndex = state.pendingSwitch.fromIndex
    state.pendingSwitch = null
    return true
  },

  /**
   * 使用所属 Tab 页面确认后的真实路由校准选中态。
   * 切换中的起点路由不会覆盖目标态，未知路由由调用方直接忽略。
   * @param {number} routeIndex 当前页面路由对应的 Tab 索引
   * @returns {{selectedIndex: number, transition: Object|null}|null} 可渲染状态
   */
  reconcileRoute: function(routeIndex) {
    if (!isTabIndex(routeIndex)) return null

    var state = getTabbarState()
    clearExpiredSwitch(state)
    var pendingSwitch = state.pendingSwitch

    if (pendingSwitch && routeIndex === pendingSwitch.fromIndex) {
      return null
    }

    if (pendingSwitch && routeIndex === pendingSwitch.toIndex) {
      state.selectedIndex = routeIndex
      state.pendingSwitch = null
      return {
        selectedIndex: routeIndex,
        transition: {
          fromIndex: pendingSwitch.fromIndex,
          toIndex: pendingSwitch.toIndex,
        },
      }
    }

    // 其他合法路由说明切换已由页面栈外部完成，实际路由优先。
    state.selectedIndex = routeIndex
    state.pendingSwitch = null
    return {
      selectedIndex: routeIndex,
      transition: null,
    }
  },
}
