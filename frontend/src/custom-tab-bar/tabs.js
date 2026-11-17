const TAB_LIST = [
  {
    pagePath: 'pages/community/index',
    text: '社区',
    icon: '/static/icons/paw.svg',
    activeIcon: '/static/icons/paw-active.svg',
  },
  {
    pagePath: 'pages/mine/index',
    text: '我的',
    icon: '/static/icons/profile.svg',
    activeIcon: '/static/icons/profile-active.svg',
  },
]

/**
 * 将页面路由或跳转路径收敛为 pages.json 中不带前缀的 pagePath。
 * @param {string} value 页面路由或跳转路径
 * @returns {string} 归一化后的页面路径
 */
function normalizePagePath(value) {
  if (!value) return ''
  return String(value).trim().replace(/^\/+/, '').split('?')[0]
}

/**
 * 通过页面路径查找 Tab 索引，未知路径返回 -1。
 * @param {string} pagePath 页面路由或跳转路径
 * @returns {number} Tab 索引
 */
function getTabIndexByPagePath(pagePath) {
  const normalizedPath = normalizePagePath(pagePath)
  if (!normalizedPath) return -1
  return TAB_LIST.findIndex(item => item.pagePath === normalizedPath)
}

/**
 * 获取指定索引的 Tab 配置。
 * @param {number} index Tab 索引
 * @returns {Object|null} Tab 配置
 */
function getTabByIndex(index) {
  return Number.isInteger(index) ? TAB_LIST[index] || null : null
}

module.exports = {
  TAB_LIST,
  getTabByIndex,
  getTabIndexByPagePath,
}
