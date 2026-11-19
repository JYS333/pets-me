import { APP_EVENTS } from '@/constants'
import { useUserStore } from '@/store'

let authEventsInstalled = false

/**
 * 统一处理鉴权失效事件。
 * 请求层只负责识别 HTTP 401，用户状态清理由 store 保持单一事实源。
 */
export function installAuthEvents() {
  if (authEventsInstalled) return
  authEventsInstalled = true

  uni.$on(APP_EVENTS.AUTH_EXPIRED, () => {
    const userStore = useUserStore()
    userStore.clearSession()
    userStore.openLogin()
  })

  uni.$on(APP_EVENTS.AUTH_SESSION_UPDATED, session => {
    const userStore = useUserStore()
    userStore.applySession(session)
    if (userStore.isRegistrationPending) {
      userStore.openRegistration()
    }
  })
}
