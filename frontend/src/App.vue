<script>
import { DEFAULT_HOME_PAGE } from '@/constants'
import { useAppStore, useThemeStore, useUserStore } from '@/store'
import { installAuthEvents } from '@/extend/auth'
import { installThemeEvents } from '@/extend/theme'
import { loadProjectFonts } from '@/utils/font'

installAuthEvents()
installThemeEvents()

export default {
  onLaunch(options) {
    const themeStore = useThemeStore()
    const userStore = useUserStore()

    useAppStore().setLaunchOptions(options)
    themeStore.initialize()
    userStore.bootstrapSession().then(isLoggedIn => {
      if (isLoggedIn) themeStore.syncFromServer()
    })
    setTimeout(loadProjectFonts, 300)
  },
  onShow(options) {
    useAppStore().setLaunchOptions(options)
  },
  onPageNotFound() {
    uni.$showToast('页面不存在')
    // 默认首页是 Tab 页，优先按 Tab 切换回退，避免本可复用的 TabBar 被整页重建。
    uni.$router.switchTab({ url: DEFAULT_HOME_PAGE }).catch(() => {
      uni.$router.reLaunch({ url: DEFAULT_HOME_PAGE })
    })
  },
}
</script>

<style lang="scss">
@import './style/index.scss';
</style>
