import {
  computed,
  ref,
} from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { useUserStore } from '@/store'
import { fetchPetDetail } from '@/service/pet'
import { isMbtiSupportedCategory } from '@/service/petCategory'
import { fetchMbtiResults } from '@/service/petMbti'
import { MBTI_DIMENSIONS } from '@/constants/mbti'
import { formatDate } from '@/utils/format'

export function useMbtiResult() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const records = ref([])
  const isLoading = ref(true)
  const errorMessage = ref('')

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const isOwner = computed(
    () =>
      Boolean(pet.value?.ownerId) &&
      pet.value.ownerId === profile.value?.id,
  )
  const isMbtiSupported = computed(() =>
    isMbtiSupportedCategory(pet.value?.category),
  )
  const selectedRecord = computed(
    () => records.value[0] || null,
  )
  const result = computed(() => selectedRecord.value?.result || null)
  const selectedTestedAt = computed(() =>
    selectedRecord.value?.createdAt
      ? formatDate(selectedRecord.value.createdAt, 'YYYY.MM.DD HH:mm')
      : '',
  )
  const dimensionRows = computed(() =>
    MBTI_DIMENSIONS.map(dimension => {
      const percentage = result.value?.percentages?.[dimension.key]
      const detail = result.value?.dimensions?.[dimension.key]
      return {
        ...dimension,
        percentage: percentage?.high ?? 50,
        selectedLabel: detail?.selectedLabel || '',
        tieBreak: result.value?.tieBreaks?.some(
          item => item.dimension === dimension.key,
        ),
      }
    }),
  )
  async function loadPage() {
    isLoading.value = true
    errorMessage.value = ''
    try {
      const [petDetail, resultRecords] = await Promise.all([
        fetchPetDetail(petId.value),
        fetchMbtiResults(petId.value),
      ])
      pet.value = petDetail
      records.value = resultRecords
    } catch (error) {
      errorMessage.value = error?.message || '性格画像暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function openRetest() {
    if (!isOwner.value || !isMbtiSupported.value) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/mbti/index?petId=${petId.value}`,
    })
  }

  onLoad(options => {
    petId.value = options.petId || ''
    if (!petId.value) {
      errorMessage.value = '缺少宠物信息。'
      isLoading.value = false
      return
    }
    loadPage()
  })

  return {
    pet,
    result,
    selectedTestedAt,
    dimensionRows,
    isLoading,
    errorMessage,
    contentHeight,
    isOwner,
    isMbtiSupported,
    loadPage,
    openRetest,
  }
}
