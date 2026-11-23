var THEME_RUNTIME_STORAGE_KEY = 'pets-me:theme-runtime'
var ACTIVE_THEME_GLOBAL_KEY = '__PETS_ME_ACTIVE_THEME__'

var DEFAULT_THEME = Object.freeze({
  surface: '#fffdf8',
  text: '#302e28',
  textSecondary: '#5f5b52',
  textMuted: '#6e6b60',
  border: '#e9e6dd',
  primary: '#bd4d37',
  primarySoft: '#f4e2d9',
  primarySelected: '#ebc8bc',
  onPrimary: '#ffffff',
  secondary: '#52664e',
  secondaryStrong: '#43563f',
  secondarySoft: '#e8ede3',
  secondarySelected: '#dbe5d4',
  secondarySolid: '#43563f',
  highlight: '#52664e',
  highlightStrong: '#43563f',
  highlightSoft: '#e8ede3',
  highlightSelected: '#dbe5d4',
  highlightSolid: '#43563f',
  onHighlight: '#ffffff',
  onHighlightSolid: '#ffffff',
  onSecondary: '#ffffff',
  onSecondaryStrong: '#ffffff',
  onSecondarySolid: '#ffffff',
  primaryShadow: 'rgba(189, 77, 55, 0.12)',
  secondaryShadow: 'rgba(82, 102, 78, 0.16)',
  shadowFloat: '0 24rpx 64rpx rgba(48, 46, 40, 0.1)',
})

function isThemePayload(value) {
  return Boolean(
    value &&
    value.surface &&
    value.text &&
    value.textSecondary &&
    value.textMuted &&
    value.primary &&
    value.primarySoft &&
    value.primaryShadow &&
    value.secondary &&
    value.secondaryStrong &&
    value.highlight &&
    value.highlightStrong &&
    value.highlightSelected &&
    value.secondaryShadow,
  )
}

function getStoredTheme() {
  try {
    var record = wx.getStorageSync(THEME_RUNTIME_STORAGE_KEY)
    return record && record.value
  } catch (error) {
    console.warn('[custom-tab-bar] 读取主题失败', error)
    return null
  }
}

function getGlobalTheme() {
  if (typeof getApp !== 'function') return null
  var app = getApp()
  return app && app.globalData
    ? app.globalData[ACTIVE_THEME_GLOBAL_KEY]
    : null
}

function getActiveTheme() {
  var theme = getGlobalTheme()
  if (!isThemePayload(theme)) theme = getStoredTheme()
  return isThemePayload(theme) ? theme : DEFAULT_THEME
}

function buildThemeStyle(theme) {
  return [
    '--tabbar-surface:' + theme.surface,
    '--tabbar-text:' + theme.text,
    '--tabbar-text-secondary:' + theme.textSecondary,
    '--tabbar-text-muted:' + theme.textMuted,
    '--tabbar-shadow-float:' + theme.shadowFloat,
    '--tabbar-primary:' + theme.primary,
    '--tabbar-primary-soft:' + theme.primarySoft,
    '--tabbar-on-primary:' + theme.onPrimary,
    '--tabbar-secondary:' + theme.secondary,
    '--tabbar-secondary-strong:' + theme.secondaryStrong,
    '--tabbar-secondary-soft:' + theme.secondarySoft,
    '--tabbar-secondary-selected:' + theme.secondarySelected,
    '--tabbar-secondary-solid:' + theme.secondarySolid,
    '--tabbar-highlight:' + theme.highlight,
    '--tabbar-highlight-strong:' + theme.highlightStrong,
    '--tabbar-highlight-soft:' + theme.highlightSoft,
    '--tabbar-highlight-selected:' + theme.highlightSelected,
    '--tabbar-highlight-solid:' + theme.highlightSolid,
    '--tabbar-on-highlight:' + theme.onHighlight,
    '--tabbar-on-highlight-solid:' + theme.onHighlightSolid,
    '--tabbar-on-secondary:' + theme.onSecondary,
    '--tabbar-on-secondary-strong:' + theme.onSecondaryStrong,
    '--tabbar-on-secondary-solid:' + theme.onSecondarySolid,
    '--tabbar-primary-shadow:' + theme.primaryShadow,
    '--tabbar-secondary-shadow:' + theme.secondaryShadow,
  ].join(';')
}

module.exports = {
  DEFAULT_THEME: DEFAULT_THEME,
  buildThemeStyle: buildThemeStyle,
  getActiveTheme: getActiveTheme,
}
