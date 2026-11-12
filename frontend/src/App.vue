<script>
import { DEFAULT_HOME_PAGE } from '@/constants'
import { useAppStore, useUserStore } from '@/store'
import { installAuthEvents } from '@/extend/auth'
import { loadProjectFonts } from '@/utils/font'

installAuthEvents()

export default {
  onLaunch(options) {
    useAppStore().setLaunchOptions(options)
    useUserStore().bootstrapSession()
    setTimeout(loadProjectFonts, 300)
  },
  onShow(options) {
    useAppStore().setLaunchOptions(options)
  },
  onPageNotFound() {
    uni.$showToast('页面不存在')
    uni.$router.reLaunch({ url: DEFAULT_HOME_PAGE })
  },
}
</script>

<style lang="scss">
@import './style/index.scss';
</style>
