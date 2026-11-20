<template>
  <pm-tag
    v-if="statusMeta.label"
    :aria-label="`审核状态：${statusMeta.label}`"
    :dot="true"
    :label="statusMeta.label"
    :tone="statusMeta.tone"
    size="small"
  />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: '',
  },
})

const STATUS_META = {
  draft: { label: '草稿', tone: 'neutral' },
  pending: { label: '审核中', tone: 'primary' },
  pending_review: { label: '审核中', tone: 'primary' },
  published: { label: '已发布', tone: 'success' },
  rejected: { label: '已驳回', tone: 'danger' },
}

const statusMeta = computed(
  () => STATUS_META[props.status] || { label: '', tone: 'neutral' },
)
</script>
