import { computed } from 'vue'
import { isMbtiSupportedCategory } from '@/service/petCategory'

export function usePetMbtiEntry({ pet, petId, isOwner }) {
  const categoryLabel = computed(
    () => pet.value?.category?.name || '分类待补充',
  )
  const rankingCategoryLabel = computed(
    () => pet.value?.category?.firstLevel?.name || '宠物',
  )
  const mbtiProfile = computed(() => pet.value?.mbti || null)
  const isMbtiSupported = computed(() =>
    isMbtiSupportedCategory(pet.value?.category),
  )

  function openMbtiTest() {
    if (!isOwner.value || !isMbtiSupported.value) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/mbti/index?petId=${petId.value}`,
    })
  }

  function openMbtiResult() {
    if (!mbtiProfile.value) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/mbti-result/index?petId=${petId.value}`,
    })
  }

  return {
    categoryLabel,
    rankingCategoryLabel,
    mbtiProfile,
    isMbtiSupported,
    openMbtiTest,
    openMbtiResult,
  }
}
