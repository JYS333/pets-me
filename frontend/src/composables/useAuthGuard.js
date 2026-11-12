import { useUserStore } from '@/store'

/**
 * 等待登录后再继续写操作；用户取消登录时返回 false。
 */
export function requireAuthentication() {
  return useUserStore().waitForAuthentication()
}
