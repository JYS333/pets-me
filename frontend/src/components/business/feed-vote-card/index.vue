<template>
  <view
    class="feed-vote-card"
    aria-role="button"
    :aria-label="`查看投票：${item.vote.question}`"
    @tap="emit('open', item)"
  >
    <view class="feed-vote-card__heading">
      <pm-tag label="投票" tone="sage" size="small" dot />
      <text class="feed-vote-card__meta pm-font-gothic">
        {{ formatCompactNumber(item.vote.totalVotes) }} 人参与
      </text>
    </view>

    <text class="feed-vote-card__question">{{ item.vote.question }}</text>

    <view class="feed-vote-card__options">
      <view
        v-for="option in previewOptions"
        :key="option.id"
        class="feed-vote-card__option"
      >
        <view
          class="feed-vote-card__option-progress"
          :style="{ width: `${getOptionPercent(option)}%` }"
        />
        <text class="feed-vote-card__option-text">{{ option.text }}</text>
        <text class="feed-vote-card__option-count">
          {{ getOptionPercent(option) }}%
        </text>
      </view>
    </view>

    <view class="feed-vote-card__footer">
      <view class="feed-vote-card__author">
        <pm-avatar
          :src="item.author?.avatarUrl"
          :name="item.author?.nickname"
          :size="40"
        />
        <text class="feed-vote-card__author-name">
          {{ item.author?.nickname }}
        </text>
      </view>
      <text class="feed-vote-card__reason-count">
        {{ item.vote.reasonCount }} 条理由
      </text>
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

const emit = defineEmits(['open'])

const previewOptions = computed(() =>
  (props.item.vote.options || []).slice(0, 3),
)

function getOptionPercent(option) {
  const total = Number(props.item.vote.totalVotes) || 0
  if (!total) return 0
  return Math.round(((Number(option.voteCount) || 0) / total) * 100)
}
</script>

<style lang="scss" scoped>
.feed-vote-card {
  display: flex;
  width: 100%;
  height: 100%;
  padding: var(--pm-space-5);
  flex-direction: column;
  background: var(--pm-color-secondary-soft);
  border-radius: var(--pm-radius-lg);

  &__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__meta {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__question {
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 31rpx;
    font-weight: 700;
    line-height: 1.4;
  }

  &__options {
    display: flex;
    flex: 1;
    flex-direction: column;
    justify-content: center;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-3);
  }

  &__option {
    position: relative;
    display: flex;
    min-height: 56rpx;
    align-items: center;
    overflow: hidden;
    padding: 0 var(--pm-space-4);
    background: rgba(255, 253, 249, 0.74);
    border-radius: var(--pm-radius-sm);
  }

  &__option-progress {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    background: var(--pm-color-secondary-soft);
  }

  &__option-text,
  &__option-count {
    position: relative;
    z-index: 1;
  }

  &__option-text {
    overflow: hidden;
    flex: 1;
    color: var(--pm-color-text);
    font-size: 23rpx;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__option-count {
    margin-left: var(--pm-space-2);
    color: var(--pm-color-secondary-strong);
    font-size: 20rpx;
    font-weight: 600;
  }

  &__footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: var(--pm-space-3);
  }

  &__author {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__author-name,
  &__reason-count {
    color: var(--pm-color-text-secondary);
    font-size: 21rpx;
  }
}
</style>
