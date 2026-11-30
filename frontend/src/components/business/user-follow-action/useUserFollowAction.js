import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store'
import { setUserFollowing } from '@/service/profile'

/**
 * 管理用户关注状态、取关确认和计数同步。
 * @param {object} options 组件依赖
 * @param {import('vue').ComputedRef<object|null>} options.person 目标用户
 * @param {import('vue').ComputedRef<boolean>} options.isSelf 是否当前用户本人
 * @returns {object} 关注交互状态与方法
 */
export function useUserFollowAction({ person, isSelf }) {
  const userStore = useUserStore()
  const { profile: currentUser } = storeToRefs(userStore)
  const isFollowModalVisible = ref(false)
  const isFollowSubmitting = ref(false)

  const canFollow = computed(
    () => Boolean(person.value?.id) && !isSelf.value,
  )
  const followButtonLabel = computed(() => {
    if (isFollowSubmitting.value) return '处理中'
    return person.value?.isFollowing ? '已关注' : '关注'
  })

  async function handleFollowAction() {
    if (!canFollow.value || isFollowSubmitting.value) return
    if (!(await userStore.waitForAuthentication())) return

    if (person.value?.isFollowing) {
      isFollowModalVisible.value = true
      return
    }
    await submitFollowChange(true)
  }

  function updateCurrentFollowingCount(isFollowing) {
    if (!currentUser.value?.id) return
    const previousCount =
      Number(currentUser.value.stats?.followingCount) || 0
    userStore.setProfile({
      ...currentUser.value,
      stats: {
        ...currentUser.value.stats,
        followingCount: Math.max(
          0,
          previousCount + (isFollowing ? 1 : -1),
        ),
      },
    })
  }

  async function submitFollowChange(nextFollowing) {
    if (!person.value || isFollowSubmitting.value) return

    const targetUser = person.value
    isFollowSubmitting.value = true

    try {
      const state = await setUserFollowing(targetUser.id, nextFollowing)
      targetUser.isFollowing = state.isFollowing
      targetUser.stats = {
        ...targetUser.stats,
        followerCount:
          state.followerCount
          ?? Math.max(
            0,
            (Number(targetUser.stats?.followerCount) || 0)
              + (state.isFollowing ? 1 : -1),
          ),
      }
      updateCurrentFollowingCount(state.isFollowing)
      isFollowModalVisible.value = false
      uni.$showToast(state.isFollowing ? '关注成功' : '已取消关注')
    } catch (error) {
      uni.$showToast(
        error?.message ||
        (nextFollowing ? '关注没有完成，请重试' : '取关没有完成，请重试'),
      )
    } finally {
      isFollowSubmitting.value = false
    }
  }

  function confirmUnfollow() {
    void submitFollowChange(false)
  }

  return {
    isFollowModalVisible,
    isFollowSubmitting,
    canFollow,
    followButtonLabel,
    handleFollowAction,
    confirmUnfollow,
  }
}
