import manager from './manager'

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
    publishOpen: false,
    entering: false,
  },

  attached() {
    if (manager.launched) return
    manager.launched = true
    this.setData({ entering: true })
    setTimeout(() => this.setData({ entering: false }), 520)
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

      manager.clicked = true
      if (wx.vibrateShort) {
        wx.vibrateShort({ type: 'light' })
      }
      wx.switchTab({ url: `/${path}` })
    },

    togglePublish() {
      this.setData({
        publishOpen: !this.data.publishOpen,
      })
    },

    closePublish() {
      this.setData({ publishOpen: false })
    },

    choosePublish(event) {
      const type = event.currentTarget.dataset.type
      this.setData({ publishOpen: false })
      wx.navigateTo({
        url:
          type === 'vote'
            ? '/packages/compose/pages/vote/index'
            : '/packages/compose/pages/post/index',
      })
    },

    stop() {},
  },
})
