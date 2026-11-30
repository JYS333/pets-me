import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store'
import { fetchPublicProfile } from '@/service/profile'

/**
 * 读取帖子作者的关注状态，供导航关注按钮使用。
 * @param {import('vue').Ref<object|null>} post 帖子详情
 * @returns {object} 作者本人判断、状态就绪标记和加载方法
 */
export function usePostAuthorFollow(post) {
  const { profile: currentUser } = storeToRefs(useUserStore())
  const authorFollowReady = ref(false)
  const isAuthorSelf = computed(
    () =>
      Boolean(post.value?.author?.id)
      && currentUser.value?.id === post.value.author.id,
  )

  async function loadAuthorFollowState(author) {
    authorFollowReady.value = false
    if (!author?.id) {
      authorFollowReady.value = true
      return
    }
    if (currentUser.value?.id === author.id) {
      author.isFollowing = false
      authorFollowReady.value = true
      return
    }

    try {
      const profile = await fetchPublicProfile(author.id)
      author.isFollowing = Boolean(profile?.isFollowing)
    } catch {
      author.isFollowing = false
    } finally {
      authorFollowReady.value = true
    }
  }

  return {
    authorFollowReady,
    isAuthorSelf,
    loadAuthorFollowState,
  }
}
