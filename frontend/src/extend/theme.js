import { APP_EVENTS } from '@/constants'
import { useThemeStore } from '@/store'

let themeEventsInstalled = false

export function installThemeEvents() {
  if (themeEventsInstalled) return
  themeEventsInstalled = true

  uni.$on(APP_EVENTS.AUTH_LOGIN_SUCCESS, () => {
    useThemeStore().syncFromServer()
  })
}
