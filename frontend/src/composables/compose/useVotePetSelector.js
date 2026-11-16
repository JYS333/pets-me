// 投票编辑器在独立页面和社区创作层内复用同一套宠物选择状态。
import {
  computed,
  ref,
} from 'vue'
import { fetchPets } from '@/service/pet'

export function useVotePetSelector() {
  const pets = ref([])
  const selectedPet = ref(null)
  const isPetPickerVisible = ref(false)
  const petLoadError = ref('')

  const petActions = computed(() => [
    ...pets.value.map(pet => ({
      label: pet.name,
      value: pet.id,
      description: pet.category?.name || '分类待补充',
    })),
    {
      label: '不关联宠物',
      value: 'none',
      description: '这条投票只记录自己的问题',
    },
  ])

  async function loadPets(preferredPetId = '') {
    try {
      pets.value = await fetchPets()
      if (preferredPetId) {
        selectedPet.value =
          pets.value.find(pet => pet.id === preferredPetId) || null
      }
    } catch {
      petLoadError.value = '宠物列表暂时没有加载出来，不影响发起投票。'
    }
  }

  function selectPet(action) {
    selectedPet.value =
      action.value === 'none'
        ? null
        : pets.value.find(pet => pet.id === action.value) || null
  }

  function showPetPicker() {
    isPetPickerVisible.value = true
  }

  return {
    selectedPet,
    isPetPickerVisible,
    petLoadError,
    petActions,
    loadPets,
    selectPet,
    showPetPicker,
  }
}
