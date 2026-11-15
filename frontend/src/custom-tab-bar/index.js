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

Component({
  data: {
    selected: 0,
    list: tabList,
    isComposeOpen: false,
    composeActionText: '发布',
    composeSubmitting: false,
    contentMode: 'post',
    composeMode: 'post',
  },

  attached() {
    this.composeStateListener = payload => {
      const currentPage = getCurrentPages().slice(-1)[0]
      if (!currentPage?.route || payload?.route !== currentPage.route) return

      this.setData({
        isComposeOpen: Boolean(payload.open),
        composeActionText: payload.actionText || '发布',
        composeSubmitting: Boolean(payload.isSubmitting),
        composeMode: payload.mode === 'vote' ? 'vote' : 'post',
      })
    }
    onComposePanelEvent(COMPOSE_PANEL_STATE, this.composeStateListener)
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
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      const selected = this.data.list.findIndex(item =>
        currentPage?.route?.includes(item.pagePath),
      )

      this.setData({
        selected: selected >= 0 ? selected : 0,
        ...(currentPage?.route === 'pages/mine/index'
          ? { contentMode: 'post' }
          : {}),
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
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]

      if (!path || currentPage?.route === path) return

      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }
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

  },
})
