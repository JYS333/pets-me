import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { PET_RANK_SPECIES_OPTIONS } from '@/constants/pet'
import { fetchPetRanking } from '@/service/pet'
import { formatCompactNumber, formatDate } from '@/utils/format'

const periodTabs = [
  { label: '上周', value: 'week', tone: 'primary' },
  { label: '上月', value: 'month', tone: 'primary' },
]

export function usePetRanking() {
  const { totalHeight } = useNavbar()
  const activePeriod = ref('week')
  const activeSpecies = ref('all')
  const ranking = ref(null)
  const isLoading = ref(true)
  const errorMessage = ref('')
  const isFilterVisible = ref(false)
  const isRulesVisible = ref(false)
  const myPetIndex = ref(0)
  let requestSequence = 0

  const contentHeight = computed(() => `calc(100vh - ${totalHeight}rpx)`)
  const items = computed(() => ranking.value?.items || [])
  const featuredPet = computed(() => items.value[0] || null)
  const runnerPets = computed(() => items.value.slice(1, 3))
  const remainingPets = computed(() =>
    activePeriod.value === 'month' ? items.value.slice(3) : items.value.slice(1),
  )
  const myPets = computed(() => ranking.value?.myPets || [])
  const filterGroups = computed(() => [
    {
      key: 'species',
      label: '物种',
      options: PET_RANK_SPECIES_OPTIONS,
    },
  ])
  const activeFilterValue = computed(() => ({ species: activeSpecies.value }))
  const speciesLabel = computed(
    () =>
      PET_RANK_SPECIES_OPTIONS.find(option => option.value === activeSpecies.value)
        ?.label || '全部',
  )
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
        species: activeSpecies.value,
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

  function applyFilters(values) {
    activeSpecies.value = values.species || 'all'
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

  onLoad(options => {
    if (options.period === 'month') activePeriod.value = 'month'
    if (options.species) activeSpecies.value = options.species
    loadRanking()
  })

  return {
    periodTabs,
    activePeriod,
    activeSpecies,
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
    isFilterVisible,
    isRulesVisible,
    filterGroups,
    activeFilterValue,
    speciesLabel,
    dateRange,
    loadRanking,
    selectPeriod,
    applyFilters,
    openPet,
    handleMyPetChange,
    formatLikes,
  }
}
