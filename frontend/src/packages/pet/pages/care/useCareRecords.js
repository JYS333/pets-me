import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import {
  CARE_TYPE_OPTIONS,
  getCareTypeLabel,
} from './careOptions'
import {
  addCareRecord,
  deleteCareRecord,
  fetchCareRecords,
  fetchPetDetail,
  fetchPets,
  updateCareRecord,
} from '@/service/pet'

const typeLabels = CARE_TYPE_OPTIONS.map(item => item.label)

export function useCareRecords() {
  const { totalHeight } = useNavbar()
  const petId = ref('')
  const pet = ref(null)
  const pets = ref([])
  const records = ref([])
  const isLoading = ref(true)
  const isSaving = ref(false)
  const isDeleting = ref(false)
  const isFormVisible = ref(false)
  const editingRecord = ref(null)
  const selectedType = ref('all')
  const isDeleteModalVisible = ref(false)
  const deleteTarget = ref(null)
  const deleteError = ref('')
  const errorMessage = ref('')
  const titleError = ref('')
  const saveError = ref('')
  const form = reactive({
    type: 'vaccine',
    title: '',
    productName: '',
    happenedAt: '',
  })

  const contentHeight = computed(() => `calc(100vh - ${totalHeight}rpx)`)
  const typeLabel = computed(() => (
    getCareTypeLabel(form.type)
  ))
  const typeIndex = computed(() => (
    Math.max(
      0,
      CARE_TYPE_OPTIONS.findIndex(item => item.value === form.type),
    )
  ))
  const formPopupTitle = computed(() => (
    editingRecord.value ? '编辑照顾记录' : '添加照顾记录'
  ))
  const filterOptions = [
    { label: '全部', value: 'all' },
    ...CARE_TYPE_OPTIONS,
  ]
  const filterLabels = filterOptions.map(item => item.label)
  const filterIndex = computed(() => (
    Math.max(
      0,
      filterOptions.findIndex(item => item.value === selectedType.value),
    )
  ))
  const filterLabel = computed(() => (
    selectedType.value === 'all'
      ? '全部'
      : getCareTypeLabel(selectedType.value)
  ))
  const petLabels = computed(() => pets.value.map(item => item.name))
  const petIndex = computed(() => (
    Math.max(0, pets.value.findIndex(item => item.id === petId.value))
  ))
  const hasPetSwitcher = computed(() => pets.value.length > 1)
  const visibleRecords = computed(() => {
    const sorted = [...records.value].sort((left, right) =>
      (right.happenedAt || '').localeCompare(left.happenedAt || ''),
    )
    return selectedType.value === 'all'
      ? sorted
      : sorted.filter(record => record.type === selectedType.value)
  })
  const deleteModalContent = computed(() => deleteError.value
    || '删除后，这条照顾记录和对应的时间线记录都会移除。')

  function resetForm() {
    Object.assign(form, {
      type: 'vaccine',
      title: '',
      productName: '',
      happenedAt: '',
    })
    titleError.value = ''
    saveError.value = ''
  }

  function openForm() {
    editingRecord.value = null
    resetForm()
    isFormVisible.value = true
  }

  function openEdit(record) {
    editingRecord.value = record
    Object.assign(form, {
      type: record.type || 'vaccine',
      title: record.title || '',
      productName: record.productName || '',
      happenedAt: record.happenedAt || '',
    })
    titleError.value = ''
    saveError.value = ''
    isFormVisible.value = true
  }

  function selectType(event) {
    const option = CARE_TYPE_OPTIONS[Number(event.detail.value)]
    form.type = option?.value || 'vaccine'
  }

  function selectFilter(event) {
    const option = filterOptions[Number(event.detail.value)]
    selectedType.value = option?.value || 'all'
  }

  async function selectPet(event) {
    const nextPet = pets.value[Number(event.detail.value)]
    if (!nextPet || nextPet.id === petId.value) return
    petId.value = nextPet.id
    pet.value = nextPet
    selectedType.value = 'all'
    await loadData()
  }

  async function loadData() {
    isLoading.value = true
    errorMessage.value = ''
    try {
      const [petDetail, careRecords, petList] = await Promise.all([
        fetchPetDetail(petId.value),
        fetchCareRecords(petId.value),
        fetchPets(),
      ])
      pet.value = petDetail
      pets.value = petList.filter(item => item.myRole === 'admin')
      records.value = careRecords
    } catch {
      errorMessage.value = '健康记录暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  async function saveRecord() {
    if (isSaving.value) return
    titleError.value = form.title.trim() ? '' : '填写记录名称。'
    if (titleError.value) return

    isSaving.value = true
    saveError.value = ''
    try {
      const payload = {
        ...form,
        title: form.title.trim(),
        productName: form.productName.trim(),
      }
      const isEditing = Boolean(editingRecord.value)
      if (editingRecord.value) {
        await updateCareRecord(
          petId.value,
          editingRecord.value.id,
          payload,
        )
      } else {
        await addCareRecord(petId.value, payload)
      }
      resetForm()
      editingRecord.value = null
      isFormVisible.value = false
      await loadData()
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast(isEditing ? '修改已保存' : '健康记录已保存')
    } catch {
      saveError.value = '保存没有成功，填写内容仍然保留。请再试一次。'
    } finally {
      isSaving.value = false
    }
  }

  function openDelete(record) {
    deleteTarget.value = record
    deleteError.value = ''
    isDeleteModalVisible.value = true
  }

  async function confirmDelete() {
    if (isDeleting.value || !deleteTarget.value) return
    isDeleting.value = true
    deleteError.value = ''
    try {
      await deleteCareRecord(petId.value, deleteTarget.value.id)
      records.value = records.value.filter(
        item => item.id !== deleteTarget.value.id,
      )
      isDeleteModalVisible.value = false
      deleteTarget.value = null
      uni.$emit(APP_EVENTS.PET_CHANGED)
      uni.$showToast('照顾记录已删除')
    } catch (error) {
      deleteError.value =
        error?.message || '删除没有成功，请稍后再试。'
    } finally {
      isDeleting.value = false
    }
  }

  onLoad(options => {
    petId.value = options.petId || ''
    loadData()
  })

  return {
    pet,
    records,
    isLoading,
    isSaving,
    isDeleting,
    isFormVisible,
    editingRecord,
    isDeleteModalVisible,
    errorMessage,
    titleError,
    saveError,
    typeLabels,
    form,
    contentHeight,
    typeLabel,
    typeIndex,
    formPopupTitle,
    filterLabels,
    filterIndex,
    filterLabel,
    petLabels,
    petIndex,
    hasPetSwitcher,
    visibleRecords,
    deleteModalContent,
    loadData,
    openForm,
    openEdit,
    selectType,
    selectFilter,
    selectPet,
    saveRecord,
    openDelete,
    confirmDelete,
  }
}
