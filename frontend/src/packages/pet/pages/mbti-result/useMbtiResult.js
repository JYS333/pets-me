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
  const selectedIndex = ref(0)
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
    () => records.value[selectedIndex.value] || null,
  )
  const result = computed(() => selectedRecord.value?.result || null)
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
  const historyItems = computed(() =>
    records.value.map(record => ({
      id: record.id,
      typeCode: record.result?.typeCode || '',
      typeName: record.result?.typeName || '',
      testedAt: formatDate(record.createdAt, 'YYYY.MM.DD HH:mm'),
    })),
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
      selectedIndex.value = 0
    } catch (error) {
      errorMessage.value = error?.message || '性格画像暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function selectHistory(index) {
    if (index < 0 || index >= records.value.length) return
    selectedIndex.value = index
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
    records,
    selectedIndex,
    selectedRecord,
    result,
    dimensionRows,
    historyItems,
    isLoading,
    errorMessage,
    contentHeight,
    isOwner,
    isMbtiSupported,
    loadPage,
    selectHistory,
    openRetest,
  }
}
