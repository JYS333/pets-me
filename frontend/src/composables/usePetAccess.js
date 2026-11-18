import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store'

/**
 * 统一解析个宠页面的查看者角色和能力，避免各页面重复用 ownerId 判断。
 * @param {import('vue').Ref<object|null>} pet 宠物数据引用
 * @returns {object} 页面权限与能力
 */
export function usePetAccess(pet) {
  const { profile } = storeToRefs(useUserStore())
  const currentUserId = computed(() => profile.value?.id || '')
  const role = computed(() => {
    if (pet.value?.myRole) return pet.value.myRole
    if (
      pet.value?.ownerId &&
      pet.value.ownerId === currentUserId.value
    ) {
      return 'admin'
    }
    return 'visitor'
  })
  const isAdmin = computed(() => role.value === 'admin')
  const isMember = computed(() => role.value === 'member')
  const isCarer = computed(() => isAdmin.value || isMember.value)
  const canManageMembers = computed(() => isAdmin.value)
  const canManageCare = computed(() => isAdmin.value)
  const canManageWall = computed(() => isAdmin.value)
  const canManagePet = computed(() => isAdmin.value)

  /**
   * 主养护人可管理全部记录，副养护人只能管理自己撰写的记录。
   * @param {object|null} event 时间线记录
   * @returns {boolean} 是否可编辑或删除
   */
  function canManageTimelineEvent(event) {
    if (!event) return isCarer.value
    if (isAdmin.value) return true
    return (
      isMember.value &&
      Boolean(currentUserId.value) &&
      event.createdById === currentUserId.value
    )
  }

  return {
    currentUserId,
    role,
    isAdmin,
    isMember,
    isCarer,
    canManageMembers,
    canManageCare,
    canManageWall,
    canManagePet,
    canManageTimelineEvent,
  }
}
