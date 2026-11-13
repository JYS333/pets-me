<template>
  <pm-action-sheet
    :model-value="speciesVisible"
    title="选择物种"
    :actions="speciesActions"
    @update:model-value="emit('update:speciesVisible', $event)"
    @select="emit('selectSpecies', $event)"
  />
  <pm-action-sheet
    :model-value="genderVisible"
    title="选择性别"
    :actions="genderActions"
    @update:model-value="emit('update:genderVisible', $event)"
    @select="emit('selectGender', $event)"
  />
  <pm-action-sheet
    :model-value="mbtiVisible"
    title="选择 MBTI"
    :actions="mbtiActions"
    @update:model-value="emit('update:mbtiVisible', $event)"
    @select="emit('selectMbti', $event)"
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
defineProps({
  speciesVisible: Boolean,
  genderVisible: Boolean,
  mbtiVisible: Boolean,
  leaveVisible: Boolean,
  speciesActions: {
    type: Array,
    default: () => [],
  },
  genderActions: {
    type: Array,
    default: () => [],
  },
  mbtiActions: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits([
  'update:speciesVisible',
  'update:genderVisible',
  'update:mbtiVisible',
  'update:leaveVisible',
  'selectSpecies',
  'selectGender',
  'selectMbti',
  'confirmLeave',
])
</script>
