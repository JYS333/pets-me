<template>
  <pet-category-picker
    :model-value="categoryVisible"
    :tree="categoryTree"
    :selected-id="selectedCategoryId"
    @update:model-value="emit('update:categoryVisible', $event)"
    @select="emit('selectCategory', $event)"
  />
  <pm-action-sheet
    :model-value="genderVisible"
    title="选择性别"
    :actions="genderActions"
    @update:model-value="emit('update:genderVisible', $event)"
    @select="emit('selectGender', $event)"
  />
  <pm-modal
    :model-value="leaveVisible"
    title="要离开创建流程吗？"
    content="当前照片和填写内容不会保存。"
    confirm-text="离开"
    cancel-text="继续编辑"
    @update:model-value="emit('update:leaveVisible', $event)"
    @confirm="emit('confirmLeave')"
  />
</template>

<script setup>
import PetCategoryPicker from './PetCategoryPicker.vue'

defineProps({
  categoryVisible: Boolean,
  genderVisible: Boolean,
  leaveVisible: Boolean,
  categoryTree: {
    type: Array,
    default: () => [],
  },
  selectedCategoryId: {
    type: String,
    default: '',
  },
  genderActions: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits([
  'update:categoryVisible',
  'update:genderVisible',
  'update:leaveVisible',
  'selectCategory',
  'selectGender',
  'confirmLeave',
])
</script>
