<template>
  <view class="timeline-header">
    <view class="timeline-header__identity">
      <pm-avatar
        :src="pet?.avatarUrl"
        :name="pet?.name"
        :size="64"
        :image-label="`${pet?.name || '宠物'}的头像`"
      />
      <view class="timeline-header__copy">
        <text class="timeline-header__name">{{ pet?.name || '小可爱' }}</text>
        <text class="timeline-header__meta">{{ petMeta }}</text>
      </view>
    </view>

    <pm-button
      v-if="canWrite"
      size="compact"
      pill
      aria-label="写一条新的时间线记录"
      @click="emit('write')"
    >
      <pm-icon name="edit" :size="26" />
      <text>写一笔</text>
    </pm-button>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { calculateAgeText } from '@/utils/format'

const props = defineProps({
  pet: {
    type: Object,
    default: null,
  },
  canWrite: Boolean,
})

const emit = defineEmits(['write'])

const petMeta = computed(() => {
  const category = props.pet?.category?.name || '宠物伙伴'
  const age = calculateAgeText(props.pet?.birthday)
  return [category, age].filter(Boolean).join(' · ')
})
</script>

<style lang="scss" scoped>
.timeline-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pm-space-3);
  padding: var(--pm-space-4) 0 var(--pm-space-5);

  &__identity {
    display: flex;
    min-width: 0;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 2rpx;
  }

  &__name,
  &__meta {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__name {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 680;
  }

  &__meta {
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }

  pm-button text {
    font-size: 26rpx;
  }
}
</style>
