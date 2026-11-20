import { computed, ref } from 'vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  fetchPetPopularity,
  togglePetLike,
} from '@/service/pet'

export function usePetPopularity(petId) {
  const popularity = ref(null)
  const isPopularityLoading = ref(true)
  const isLikeSubmitting = ref(false)
  const popularityError = ref('')
  const weeklyRank = computed(() => popularity.value?.weeklyRank)
  const hasWeeklyRank = computed(
    () =>
      weeklyRank.value?.isRanked === true &&
      Number(weeklyRank.value?.rank) > 0,
  )
  const isLiked = computed(() =>
    Boolean(popularity.value?.like?.isLiked),
  )

  async function loadPopularity({ silent = false } = {}) {
    const shouldShowLoading = !silent || !popularity.value
    if (shouldShowLoading) isPopularityLoading.value = true
    popularityError.value = ''
    try {
      popularity.value = await fetchPetPopularity(petId.value)
    } catch {
      if (shouldShowLoading) popularity.value = null
      if (shouldShowLoading) {
        popularityError.value = '喜爱统计暂时没有加载出来。'
      }
    } finally {
      isPopularityLoading.value = false
    }
  }

  async function handleLike() {
    if (isLikeSubmitting.value || !popularity.value?.like) return
    if (!(await requireAuthentication())) return

    const previous = popularity.value.like.isLiked
    popularity.value.like.isLiked = !previous
    isLikeSubmitting.value = true
    try {
      const result = await togglePetLike(petId.value, !previous)
      popularity.value.like.isLiked = Boolean(result.isLiked)
      uni.$showToast(result.isLiked ? '已经送出喜爱' : '已取消喜爱')
    } catch (error) {
      popularity.value.like.isLiked = previous
      uni.$showToast(error?.message || '送出喜爱失败，请稍后重试')
    } finally {
      isLikeSubmitting.value = false
    }
  }

  return {
    popularity,
    isPopularityLoading,
    isLikeSubmitting,
    popularityError,
    weeklyRank,
    hasWeeklyRank,
    isLiked,
    loadPopularity,
    handleLike,
  }
}
