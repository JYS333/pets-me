const tabList = [
  {
    pagePath: 'pages/community/index',
    text: '社区',
  },
  {
    pagePath: 'pages/mine/index',
    text: '我的',
  },
]

Component({
  data: {
    selected: 0,
    list: tabList,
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
      })
    },

    switchTab(event) {
      const path = event.currentTarget.dataset.path
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]

      if (!path || currentPage?.route === path) return

      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }
      wx.switchTab({ url: `/${path}` })
    },

  },
})
