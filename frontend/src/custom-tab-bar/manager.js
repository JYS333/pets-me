var TABBAR_STATE_KEY = '__PETS_ME_CUSTOM_TABBAR_STATE__'
var SWITCH_MODE_TAP = 'tap'
var localState = {
  switchMode: '',
  selectedIndex: null,
  previousIndex: null,
}

function getTabbarState() {
  if (typeof getApp !== 'function') return localState

  var app = getApp()
  if (!app) return localState
  if (!app.globalData) app.globalData = {}
  if (!app.globalData[TABBAR_STATE_KEY]) {
    app.globalData[TABBAR_STATE_KEY] = {
      switchMode: '',
      selectedIndex: null,
      previousIndex: null,
    }
  }

  return app.globalData[TABBAR_STATE_KEY]
}

module.exports = {
  SWITCH_MODE_TAP: SWITCH_MODE_TAP,

  setSwitchMode: function(mode) {
    getTabbarState().switchMode = mode || ''
  },

  /** 读取并清空本次切换方式，避免 attached 与 onShow 重复播放。 */
  consumeSwitchMode: function() {
    var state = getTabbarState()
    var mode = state.switchMode
    state.switchMode = ''
    return mode || ''
  },

  getSelectedIndex: function() {
    return getTabbarState().selectedIndex
  },

  setSelectedIndex: function(index) {
    getTabbarState().selectedIndex = Number.isInteger(index) ? index : null
  },

  getPreviousIndex: function() {
    return getTabbarState().previousIndex
  },

  setPreviousIndex: function(index) {
    getTabbarState().previousIndex = Number.isInteger(index) ? index : null
  },
}
