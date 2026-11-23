const tabIcon = require('./tab-icon')
const { TAB_LIST } = require('./tabs')

function buildIndicatorStyle(index) {
  return `transform: translateX(${index * 100}%);`
}

function buildComposeActionIcon(theme) {
  return tabIcon.loadIconDataUrl('/static/icons/publish.svg', theme.onPrimary)
}

function buildTabList(theme) {
  return TAB_LIST.map(item => ({
    ...item,
    icon: tabIcon.loadIconDataUrl(item.icon, theme.textMuted),
    activeIcon: tabIcon.loadIconDataUrl(
      item.activeIcon,
      theme.highlightStrong,
    ),
  }))
}

module.exports = {
  buildComposeActionIcon,
  buildIndicatorStyle,
  buildTabList,
}
