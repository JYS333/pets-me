<script>
import { DEFAULT_HOME_PAGE } from '@/constants'
import { useAppStore } from '@/store'

export default {
  onLaunch(options) {
    useAppStore().setLaunchOptions(options)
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
