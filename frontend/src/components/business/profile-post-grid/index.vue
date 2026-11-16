<template>
  <view class="profile-post-grid">
    <view
      v-for="item in items"
      :key="item.id"
      class="profile-post-card"
      aria-role="button"
      :aria-label="`查看文章：${item.content}`"
      hover-class="profile-post-card--pressed"
      @tap="emit('open', item)"
      @longpress="emit('longpress', item)"
    >
      <view class="profile-post-card__image">
        <pm-image
          :src="item.coverUrl"
          width="100%"
          height="100%"
          :radius="24"
          mode="aspectFill"
          :image-label="item.content"
        />
      </view>
      <text class="profile-post-card__content">
        {{ item.content }}
      </text>
      <text class="profile-post-card__meta">
        {{ formatDate(item.createdAt, 'MM月DD日') }}
        · {{ formatCompactNumber(item.likeCount) }} 喜欢
      </text>
    </view>
  </view>
</template>

<script setup>
import {
  formatCompactNumber,
  formatDate,
} from '@/utils/format'

defineProps({
  items: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['open', 'longpress'])
</script>

<style lang="scss" scoped>
.profile-post-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--pm-space-4);
}

.profile-post-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.72;
  }

  &__image {
    width: 100%;
    height: 360rpx;
    overflow: hidden;
    background: var(--pm-color-surface-muted);
  }

  &__content {
    display: -webkit-box;
    overflow: hidden;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text);
    font-size: 25rpx;
    font-weight: 600;
    line-height: 1.55;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  &__meta {
    margin-top: 4rpx;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }
}
</style>
