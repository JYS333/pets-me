<template>
  <view
    class="feed-vote-card"
    aria-role="button"
    :aria-label="`查看投票：${item.vote.question}`"
    @tap="emit('open', item)"
  >
    <view class="feed-vote-card__heading">
      <view
        class="feed-vote-card__author"
        aria-role="button"
        :aria-label="`查看${item.author?.nickname}的个人主页`"
        @tap.stop="emit('author', item)"
      >
        <pm-avatar
          :src="item.author?.avatarUrl"
          :name="item.author?.nickname"
          :size="40"
        />
        <text class="feed-vote-card__author-name">
          {{ item.author?.nickname }}
        </text>
      </view>
      <pm-tag label="单选 · 必填理由" tone="sage" />
    </view>

    <text class="feed-vote-card__question">{{ item.vote.question }}</text>

    <view class="feed-vote-card__options">
      <view
        v-for="option in previewOptions"
        :key="option.id"
        class="feed-vote-card__option"
      >
        <view class="feed-vote-card__option-radio" />
        <text class="feed-vote-card__option-text">{{ option.text }}</text>
      </view>
    </view>

    <view class="feed-vote-card__footer">
      <text>{{ formatCompactNumber(item.vote.totalVotes) }} 人参与</text>
      <view class="feed-vote-card__deadline">
        <text>{{ deadlineText }}</text>
        <pm-icon name="arrow-left" :size="22" :rotate="180" />
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { formatCompactNumber } from '@/utils/format'

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
})

const emit = defineEmits(['open', 'author'])

const previewOptions = computed(() =>
  (props.item.vote.options || []).slice(0, 3),
)

const deadlineText = computed(() => {
  const endsAt = itemTimestamp(props.item.vote.endsAt)
  if (!endsAt) return '进行中'
  const remaining = endsAt - Date.now()
  if (remaining <= 0) return '已截止'
  if (remaining >= 86400000) return `${Math.ceil(remaining / 86400000)} 天后截止`
  return `${Math.max(1, Math.ceil(remaining / 3600000))} 小时后截止`
})

function itemTimestamp(value) {
  const timestamp = new Date(value).getTime()
  return Number.isFinite(timestamp) ? timestamp : 0
}
</script>

<style lang="scss" scoped>
.feed-vote-card {
  display: flex;
  width: 100%;
  height: 100%;
  padding: 24rpx 16rpx 32rpx;
  flex-direction: column;
  background: transparent;

  &__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__author {
    display: flex;
    min-width: 0;
    min-height: 72rpx;
    align-items: center;
    gap: 8rpx;
  }

  &__author-name {
    overflow: hidden;
    color: var(--pm-color-text-muted);
    font-size: 24rpx;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__question {
    margin-top: 22rpx;
    color: var(--pm-color-text);
    font-size: 38rpx;
    font-weight: 650;
    line-height: 1.5;
    letter-spacing: -1rpx;
  }

  &__options {
    display: flex;
    flex-direction: column;
    gap: 12rpx;
    margin-top: 24rpx;
  }

  &__option {
    display: flex;
    min-height: 78rpx;
    align-items: center;
    gap: 16rpx;
    padding: 0 20rpx;
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
    border-radius: 20rpx;
  }

  &__option-radio {
    width: 22rpx;
    height: 22rpx;
    border: 2rpx solid var(--pm-color-secondary);
    border-radius: 50%;
  }

  &__option-text {
    overflow: hidden;
    flex: 1;
    color: var(--pm-color-text);
    font-size: 24rpx;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 22rpx;
    color: var(--pm-color-text-muted);
    font-size: 24rpx;
  }

  &__deadline {
    display: flex;
    align-items: center;
    gap: 6rpx;
  }
}
</style>
