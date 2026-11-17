const {
  COMPOSE_PANEL_FORCE_CLOSE,
  COMPOSE_PANEL_CLOSE_REQUEST,
  COMPOSE_PANEL_OPEN,
  COMPOSE_PANEL_STATE,
  COMPOSE_PANEL_SUBMIT,
  emitComposePanelEvent,
  offComposePanelEvent,
  onComposePanelEvent,
} = require('./event-bus')
const tabbarManager = require('./manager')
const tabIcon = require('./tab-icon')

const INDICATOR_SLIDE_START_DELAY_MS = 32

const tabList = [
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

function getCurrentPage() {
  const pages = getCurrentPages()
  return pages[pages.length - 1] || null
}

function getCurrentTabIndex(list) {
  const currentPage = getCurrentPage()
  if (!currentPage?.route) return 0

  const index = list.findIndex(item => currentPage.route.includes(item.pagePath))
  return index >= 0 ? index : 0
}

function findTabIndexByPath(list, path) {
  return list.findIndex(item => path?.includes(item.pagePath))
}

function buildIndicatorStyle(index) {
  return `transform: translateX(${index * 100}%);`
}

function buildComposeActionIcon(mode) {
  const iconPath = mode === 'vote'
    ? '/static/icons/vote.svg'
    : '/static/icons/publish.svg'
  return tabIcon.loadIconDataUrl(iconPath, '#ffffff')
}

Component({
  data: {
    selected: 0,
    list: tabList,
    indicatorStyle: buildIndicatorStyle(0),
    indicatorSliding: false,
    indicatorBouncing: false,
    isComposeOpen: false,
    composeActionText: '发布',
    composeActionIcon: buildComposeActionIcon('post'),
    composeSubmitting: false,
    contentMode: 'post',
    composeMode: 'post',
  },

  attached() {
    this.composeStateListener = payload => {
      const currentPage = getCurrentPage()
      if (!currentPage?.route || payload?.route !== currentPage.route) return

      this.setData({
        isComposeOpen: Boolean(payload.open),
        composeActionText: payload.actionText || '发布',
        composeActionIcon: buildComposeActionIcon(payload.mode),
        composeSubmitting: Boolean(payload.isSubmitting),
        composeMode: payload.mode === 'vote' ? 'vote' : 'post',
      })
    }
    onComposePanelEvent(COMPOSE_PANEL_STATE, this.composeStateListener)

    const cachedIndex = tabbarManager.getSelectedIndex()
    const targetIndex = Number.isInteger(cachedIndex) &&
      cachedIndex >= 0 &&
      cachedIndex < this.data.list.length
      ? cachedIndex
      : getCurrentTabIndex(this.data.list)
    const switchMode = tabbarManager.consumeSwitchMode()
    const previousIndex = tabbarManager.getPreviousIndex()
    const shouldSlide = switchMode === tabbarManager.SWITCH_MODE_TAP &&
      Number.isInteger(previousIndex) &&
      previousIndex >= 0 &&
      previousIndex < this.data.list.length &&
      previousIndex !== targetIndex

    tabbarManager.setSelectedIndex(targetIndex)
    this.setData({
      selected: targetIndex,
      indicatorStyle: buildIndicatorStyle(
        shouldSlide ? previousIndex : targetIndex,
      ),
      indicatorSliding: false,
      indicatorBouncing: false,
    }, () => {
      if (!shouldSlide) return

      setTimeout(() => {
        this.setData({
          indicatorSliding: true,
          indicatorBouncing: true,
          indicatorStyle: buildIndicatorStyle(targetIndex),
        })
      }, INDICATOR_SLIDE_START_DELAY_MS)
    })
  },

  detached() {
    offComposePanelEvent(COMPOSE_PANEL_STATE, this.composeStateListener)
  },

  pageLifetimes: {
    show() {
      this.active()
    },
  },

  methods: {
    active() {
      const currentPage = getCurrentPage()
      const selected = getCurrentTabIndex(this.data.list)
      tabbarManager.setSelectedIndex(selected)
      const switchMode = tabbarManager.consumeSwitchMode()

      if (switchMode) {
        this.playSwitchFeedback(selected)
        return
      }

      if (this.data.selected === selected) {
        if (currentPage?.route === 'pages/mine/index') {
          this.setData({ contentMode: 'post' })
        }
        return
      }

      this.setData({
        selected,
        indicatorStyle: buildIndicatorStyle(selected),
        ...(currentPage?.route === 'pages/mine/index'
          ? { contentMode: 'post' }
          : {}),
      })
    },

    playSwitchFeedback(targetIndex) {
      const previousIndex = tabbarManager.getPreviousIndex()
      tabbarManager.setPreviousIndex(null)
      const shouldSlide = Number.isInteger(previousIndex) &&
        previousIndex >= 0 &&
        previousIndex < this.data.list.length &&
        previousIndex !== targetIndex

      this.setData({
        selected: targetIndex,
        indicatorSliding: false,
        indicatorBouncing: false,
        indicatorStyle: buildIndicatorStyle(
          shouldSlide ? previousIndex : targetIndex,
        ),
      }, () => {
        setTimeout(() => {
          this.setData({
            indicatorSliding: shouldSlide,
            indicatorBouncing: true,
            indicatorStyle: buildIndicatorStyle(targetIndex),
          })
        }, INDICATOR_SLIDE_START_DELAY_MS)
      })
    },

    setContentMode(mode) {
      this.setData({
        contentMode: mode === 'vote' ? 'vote' : 'post',
      })
    },

    switchTab(event) {
      if (this.data.isComposeOpen) return

      const path = event.currentTarget.dataset.path
      const currentPage = getCurrentPage()

      if (!path || currentPage?.route === path) return

      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }
      tabbarManager.setPreviousIndex(this.data.selected)
      tabbarManager.setSelectedIndex(findTabIndexByPath(this.data.list, path))
      tabbarManager.setSwitchMode(tabbarManager.SWITCH_MODE_TAP)
      wx.switchTab({ url: `/${path}` })
    },

    openComposePanel() {
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      if (!currentPage?.route || this.data.isComposeOpen) return

      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }

      this.setData({
        isComposeOpen: true,
        composeActionText: '发布',
        composeActionIcon: buildComposeActionIcon(this.data.contentMode),
        composeSubmitting: false,
      })
      const listenerCount = emitComposePanelEvent(COMPOSE_PANEL_OPEN, {
        route: currentPage.route,
        mode: this.data.contentMode,
      })

      if (!listenerCount) this.setData({ isComposeOpen: false })
    },

    forceCloseComposePanel() {
      if (!this.data.isComposeOpen) return

      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      emitComposePanelEvent(COMPOSE_PANEL_FORCE_CLOSE, {
        route: currentPage?.route || '',
      })
      this.setData({ isComposeOpen: false })
    },

    requestCloseComposePanel() {
      if (!this.data.isComposeOpen) return false

      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      emitComposePanelEvent(COMPOSE_PANEL_CLOSE_REQUEST, {
        route: currentPage?.route || '',
      })
      return true
    },

    submitComposePanel() {
      if (!this.data.isComposeOpen || this.data.composeSubmitting) return
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      emitComposePanelEvent(COMPOSE_PANEL_SUBMIT, {
        route: currentPage?.route || '',
      })
    },

    onIndicatorAnimationEnd() {
      if (!this.data.indicatorBouncing) return
      this.setData({ indicatorBouncing: false })
    },

  },
})
