<template>
  <view
    class="feed-post-card"
    aria-role="button"
    :aria-label="`查看动态：${item.content}`"
    @tap="emit('open', item)"
  >
    <view class="feed-post-card__cover">
      <pm-image
        :src="item.coverUrl"
        width="100%"
        height="100%"
        :radius="0"
        mode="aspectFill"
        :image-label="item.content"
        :retryable="true"
      />
    </view>

    <view class="feed-post-card__body">
      <text class="feed-post-card__content">{{ item.content }}</text>
      <view class="feed-post-card__footer">
        <view class="feed-post-card__author">
          <pm-avatar
            :src="item.author?.avatarUrl"
            :name="item.author?.nickname"
            :size="42"
          />
          <text class="feed-post-card__author-name">
            {{ item.author?.nickname }}
          </text>
        </view>
        <view
          class="feed-post-card__like"
          :class="{ 'feed-post-card__like--active': item.isLiked }"
          aria-role="button"
          :aria-label="item.isLiked ? '取消点赞' : '点赞'"
          @tap.stop="handleLike"
        >
          <view class="heart-icon" aria-hidden="true" />
          <text class="feed-post-card__like-count pm-font-gothic">
            {{ formatCompactNumber(item.likeCount) }}
          </text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { formatCompactNumber } from '@/utils/format'

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
})

const emit = defineEmits(['open', 'like'])

function handleLike() {
  emit('like', {
    item: props.item,
    liked: !props.item.isLiked,
  })
}
</script>

<style lang="scss" scoped>
.feed-post-card {
  display: flex;
  width: 100%;
  height: 100%;
  overflow: visible;
  flex-direction: column;
  background: transparent;

  &__cover {
    min-height: 0;
    overflow: hidden;
    flex: 1;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-lg);
  }

  &__body {
    display: flex;
    flex: 0 0 180rpx;
    flex-direction: column;
    justify-content: space-between;
    padding: var(--pm-space-3) var(--pm-space-2) 0;
  }

  &__content {
    display: -webkit-box;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: 25rpx;
    font-weight: 550;
    line-height: 1.5;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  &__footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: var(--pm-space-3);
  }

  &__author {
    display: flex;
    min-width: 0;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__author-name {
    overflow: hidden;
    color: var(--pm-color-text-secondary);
    font-size: 20rpx;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__like {
    display: flex;
    min-width: 80rpx;
    min-height: var(--pm-control-height);
    align-items: center;
    justify-content: flex-end;
    gap: 8rpx;
    color: var(--pm-color-text-muted);

    &--active {
      color: var(--pm-color-primary);
    }
  }

  &__like-count {
    font-size: 21rpx;
  }
}

.heart-icon {
  position: relative;
  width: 22rpx;
  height: 22rpx;
  background: currentColor;
  transform: rotate(45deg);

  &::before,
  &::after {
    content: '';
    position: absolute;
    width: 22rpx;
    height: 22rpx;
    background: currentColor;
    border-radius: 50%;
  }

  &::before {
    top: -11rpx;
    left: 0;
  }

  &::after {
    top: 0;
    left: -11rpx;
  }
}
</style>
