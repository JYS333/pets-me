import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { fetchPetRanking } from '@/service/pet'
import { useUserStore } from '@/store'
import {
  createFirstLevelCategoryOptions,
  fetchPetCategories,
} from '@/service/petCategory'
import { formatCompactNumber, formatDate } from '@/utils/format'

const periodTabs = [
  { label: '上周', value: 'week', tone: 'primary' },
  { label: '上月', value: 'month', tone: 'primary' },
]
const RANKING_TOOLBAR_HEIGHT = 96

export function usePetRanking() {
  const { profile } = storeToRefs(useUserStore())
  const { totalHeight } = useNavbar()
  const activePeriod = ref('week')
  const activeCategory = ref('all')
  const categoryTree = ref([])
  const ranking = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const isRulesVisible = ref(false)
  const myPetIndex = ref(0)
  let requestSequence = 0

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight + RANKING_TOOLBAR_HEIGHT}rpx)`,
  )
  const items = computed(() => ranking.value?.items || [])
  const featuredPet = computed(() => items.value[0] || null)
  const runnerPets = computed(() => items.value.slice(1, 3))
  const remainingPets = computed(() => items.value.slice(3))
  const myPets = computed(() => {
    const currentUserId = profile.value?.id
    if (!currentUserId) return []
    return items.value.filter(item => item.ownerId === currentUserId)
  })
  const categoryOptions = computed(() => (
    createFirstLevelCategoryOptions(categoryTree.value)
  ))
  const categoryLabels = computed(() => (
    categoryOptions.value.map(item => item.label)
  ))
  const categoryIndex = computed(() => (
    Math.max(
      0,
      categoryOptions.value.findIndex(
        item => item.value === activeCategory.value,
      ),
    )
  ))
  const activeCategoryLabel = computed(() => (
    categoryOptions.value.find(item => item.value === activeCategory.value)
      ?.label || '全部'
  ))
  const dateRange = computed(() => {
    if (!ranking.value) return ''
    return `${formatDate(ranking.value.periodStart, 'YYYY.MM.DD')} — ${formatDate(
      ranking.value.periodEnd,
      'MM.DD',
    )}`
  })

  async function loadRanking() {
    const sequence = ++requestSequence
    isLoading.value = true
    errorMessage.value = ''
    try {
      const result = await fetchPetRanking({
        period: activePeriod.value,
        category: activeCategory.value,
      })
      if (sequence === requestSequence) {
        ranking.value = result
        myPetIndex.value = 0
      }
    } catch {
      if (sequence === requestSequence) {
        ranking.value = null
        errorMessage.value = '人气榜暂时没有加载出来，请稍后重试。'
      }
    } finally {
      if (sequence === requestSequence) isLoading.value = false
    }
  }

  function selectPeriod(value) {
    if (value === activePeriod.value) return
    activePeriod.value = value
    loadRanking()
  }

  function selectCategory(event) {
    const option = categoryOptions.value[Number(event.detail.value)]
    const nextCategory = option?.value || 'all'
    if (nextCategory === activeCategory.value) return
    activeCategory.value = nextCategory
    loadRanking()
  }

  function openPet(item) {
    if (!item?.petId) return
    uni.$router.navigateTo({
      url: `/packages/pet/pages/detail/index?petId=${item.petId}`,
    })
  }

  function handleMyPetChange(event) {
    myPetIndex.value = Number(event.detail.current) || 0
  }

  function formatLikes(value) {
    return formatCompactNumber(value)
  }

  async function initializePage(options) {
    if (options.period === 'month') activePeriod.value = 'month'
    if (options.category) activeCategory.value = options.category
    try {
      categoryTree.value = await fetchPetCategories()
    } catch {
      categoryTree.value = []
    }
    await loadRanking()
  }

  onLoad(initializePage)

  return {
    periodTabs,
    activePeriod,
    activeCategory,
    ranking,
    items,
    featuredPet,
    runnerPets,
    remainingPets,
    myPets,
    myPetIndex,
    contentHeight,
    isLoading,
    errorMessage,
    isRulesVisible,
    categoryLabels,
    categoryIndex,
    activeCategoryLabel,
    dateRange,
    loadRanking,
    selectPeriod,
    selectCategory,
    openPet,
    handleMyPetChange,
    formatLikes,
  }
}
