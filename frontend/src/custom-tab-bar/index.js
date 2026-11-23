const {
  COMPOSE_PANEL_FORCE_CLOSE,
  COMPOSE_PANEL_CLOSE_REQUEST,
  COMPOSE_PANEL_OPEN,
  COMPOSE_PANEL_STATE,
  COMPOSE_PANEL_SUBMIT,
  THEME_CHANGED,
  emitComposePanelEvent,
  offComposePanelEvent,
  onComposePanelEvent,
} = require('./event-bus')
const tabbarManager = require('./manager')
const themeRuntime = require('./theme')
const {
  buildComposeActionIcon,
  buildIndicatorStyle,
  buildTabList,
} = require('./view-state')
const {
  getTabByIndex,
  getTabIndexByPagePath,
} = require('./tabs')

const INDICATOR_SLIDE_START_DELAY_MS = 32

function getCurrentPage() {
  const pages = getCurrentPages()
  return pages[pages.length - 1] || null
}

function isValidTabIndex(list, index) {
  return Number.isInteger(index) && index >= 0 && index < list.length
}

Component({
  data: {
    selected: 0,
    list: buildTabList(themeRuntime.DEFAULT_THEME),
    themeStyle: themeRuntime.buildThemeStyle(themeRuntime.DEFAULT_THEME),
    indicatorStyle: buildIndicatorStyle(0),
    indicatorSliding: false,
    indicatorBouncing: false,
    isComposeOpen: false,
    composeActionText: '发布',
    composeActionIcon: buildComposeActionIcon(themeRuntime.DEFAULT_THEME),
    composeSubmitting: false,
    contentMode: 'post',
    composeMode: 'post',
  },

  attached() {
    this.isComponentAttached = true
    this.indicatorTimer = null
    this.syncTheme()
    this.composeStateListener = payload => {
      const currentPage = getCurrentPage()
      if (!currentPage?.route || payload?.route !== currentPage.route) return

      const composeMode = payload.mode === 'vote' ? 'vote' : 'post'
      this.setData({
        isComposeOpen: Boolean(payload.open),
        composeActionText: payload.actionText || '发布',
        composeActionIcon: buildComposeActionIcon(this.activeTheme),
        composeSubmitting: Boolean(payload.isSubmitting),
        composeMode,
      })
    }
    onComposePanelEvent(COMPOSE_PANEL_STATE, this.composeStateListener)
    this.themeChangeListener = () => this.syncTheme()
    onComposePanelEvent(THEME_CHANGED, this.themeChangeListener)

    const snapshot = tabbarManager.getSnapshot()
    const targetIndex = isValidTabIndex(this.data.list, snapshot.selectedIndex)
      ? snapshot.selectedIndex
      : 0
    const previousIndex = snapshot.pendingSwitch?.fromIndex
    this.setData({
      selected: targetIndex,
      indicatorStyle: buildIndicatorStyle(
        isValidTabIndex(this.data.list, previousIndex)
          ? previousIndex
          : targetIndex,
      ),
      indicatorSliding: false,
      indicatorBouncing: false,
    })
  },

  pageLifetimes: {
    show() {
      this.syncTheme()
    },
  },

  detached() {
    this.isComponentAttached = false
    this.clearIndicatorTimer()
    offComposePanelEvent(COMPOSE_PANEL_STATE, this.composeStateListener)
    offComposePanelEvent(THEME_CHANGED, this.themeChangeListener)
  },

  methods: {
    syncTheme() {
      const theme = themeRuntime.getActiveTheme()
      this.activeTheme = theme
      this.setData({
        list: buildTabList(theme),
        themeStyle: themeRuntime.buildThemeStyle(theme),
        composeActionIcon: buildComposeActionIcon(theme),
      })
    },

    /**
     * 使用所属 Tab 页面的真实路由同步选中态。
     * @param {string} route 当前 Tab 页面路由
     */
    syncCurrentRoute(route) {
      const routeIndex = getTabIndexByPagePath(
        route || getCurrentPage()?.route,
      )
      if (routeIndex < 0) return

      const selection = tabbarManager.reconcileRoute(routeIndex)
      if (!selection) return
      this.applySelection(selection.selectedIndex, selection.transition)
    },

    /**
     * 渲染已确认的选中态，并用一次独立动画展示切换方向。
     * @param {number} selectedIndex 选中 Tab 索引
     * @param {{fromIndex: number, toIndex: number}|null} transition 切换事务
     */
    applySelection(selectedIndex, transition) {
      this.clearIndicatorTimer()
      const selectedTab = getTabByIndex(selectedIndex)
      const shouldAnimate = transition &&
        transition.fromIndex !== transition.toIndex
      const contentModeData = selectedTab?.pagePath === 'pages/mine/index'
        ? { contentMode: 'post' }
        : {}

      this.setData({
        selected: selectedIndex,
        indicatorSliding: false,
        indicatorBouncing: false,
        indicatorStyle: buildIndicatorStyle(
          shouldAnimate ? transition.fromIndex : selectedIndex,
        ),
        ...contentModeData,
      }, () => {
        if (!shouldAnimate || !this.isComponentAttached) return

        this.indicatorTimer = setTimeout(() => {
          this.indicatorTimer = null
          if (!this.isComponentAttached) return
          this.setData({
            indicatorSliding: true,
            indicatorBouncing: true,
            indicatorStyle: buildIndicatorStyle(selectedIndex),
          })
        }, INDICATOR_SLIDE_START_DELAY_MS)
      })
    },

    clearIndicatorTimer() {
      if (!this.indicatorTimer) return
      clearTimeout(this.indicatorTimer)
      this.indicatorTimer = null
    },

    setContentMode(mode) {
      const contentMode = mode === 'vote' ? 'vote' : 'post'
      this.setData({
        contentMode,
      })
    },

    switchTab(event) {
      if (this.data.isComposeOpen) return

      const path = event.currentTarget.dataset.path
      const targetIndex = getTabIndexByPagePath(path)
      const currentPage = getCurrentPage()
      const currentIndex = getTabIndexByPagePath(currentPage?.route)

      if (targetIndex < 0 || currentIndex < 0) return

      if (targetIndex === currentIndex) {
        const pendingSwitch = tabbarManager.getSnapshot().pendingSwitch
        if (pendingSwitch && pendingSwitch.toIndex !== currentIndex) {
          tabbarManager.cancelSwitch(pendingSwitch.toIndex)
        }
        this.syncCurrentRoute(currentPage.route)
        return
      }

      // 一次只允许一个切页事务，避免连续点击产生相互覆盖的原生跳转。
      if (tabbarManager.getSnapshot().pendingSwitch) return

      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }
      if (!tabbarManager.beginSwitch(currentIndex, targetIndex)) return
      wx.switchTab({
        url: `/${path}`,
        fail: () => {
          tabbarManager.cancelSwitch(targetIndex)
          this.syncCurrentRoute(currentPage.route)
        },
      })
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
        composeActionIcon: buildComposeActionIcon(this.activeTheme),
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
