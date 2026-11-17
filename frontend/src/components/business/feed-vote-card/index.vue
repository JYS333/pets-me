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
      <view
        class="feed-vote-card__more"
        aria-role="button"
        aria-label="更多操作"
        @tap.stop="emit('menu', item)"
      >
        <pm-icon
          name="more"
          :size="30"
          color="var(--pm-color-text-muted)"
        />
      </view>
    </view>

    <text class="feed-vote-card__question pm-type-title">
      {{ item.vote.question }}
    </text>

    <view class="feed-vote-card__options-layout">
      <vote-image-deck
        v-if="item.vote.images?.length"
        :images="item.vote.images"
        :height="optionLayoutHeight"
        @gesture-start="emit('image-gesture-start')"
        @gesture-end="emit('image-gesture-end')"
      />
      <view class="feed-vote-card__options">
        <view
          v-for="option in previewOptions"
          :key="option.id"
          class="feed-vote-card__option"
          :class="{
            'feed-vote-card__option--selected': selectedOptionId === option.id,
            'feed-vote-card__option--loading': isVoting,
          }"
          aria-role="radio"
          :aria-checked="selectedOptionId === option.id"
          :aria-disabled="isVoting"
          @tap.stop="toggleOption(option)"
        >
          <pm-icon
            v-if="selectedOptionId === option.id"
            name="checked-fill"
            :size="30"
            color="var(--pm-color-secondary-strong)"
          />
          <view v-else class="feed-vote-card__option-radio" />
          <text class="feed-vote-card__option-text pm-type-body-small">
            {{ option.text }}
          </text>
        </view>
      </view>
    </view>

    <view class="feed-vote-card__footer">
      <text>{{ formatCompactNumber(item.vote.totalVotes) }} 人参与</text>
      <text class="feed-vote-card__deadline">
        {{ isVoting ? '处理中' : deadlineText }}
      </text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { formatCompactNumber } from '@/utils/format'
import VoteImageDeck from '@/components/business/vote-image-deck/index.vue'

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
  isVoting: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits([
  'open',
  'author',
  'menu',
  'vote',
  'image-gesture-start',
  'image-gesture-end',
])
const selectedOptionId = computed(
  () => props.item.vote.selectedOptionId || '',
)

const previewOptions = computed(() =>
  (props.item.vote.options || []).slice(0, 4),
)
const optionLayoutHeight = computed(
  () => previewOptions.value.length * 88 +
    Math.max(0, previewOptions.value.length - 1) * 8,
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

function toggleOption(option) {
  if (props.isVoting) return
  const isCurrentVote = props.item.vote.hasVoted &&
    selectedOptionId.value === option.id
  if (props.item.vote.hasVoted && !isCurrentVote) {
    return
  }

  emit('vote', {
    item: props.item,
    optionId: option.id,
    cancel: isCurrentVote,
  })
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
    margin-top: 12rpx;
    color: var(--pm-color-text);
    font-weight: 650;
    letter-spacing: -1rpx;
  }

  &__more {
    display: flex;
    width: 56rpx;
    height: 56rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
  }

  &__options-layout {
    display: flex;
    align-items: flex-start;
    gap: var(--pm-space-2);
    margin-top: 24rpx;
  }

  &__options {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 8rpx;
  }

  &__option {
    display: flex;
    min-height: 88rpx;
    align-items: center;
    gap: 16rpx;
    padding: 0 20rpx;
    color: var(--pm-color-secondary-strong);
    background: var(--pm-color-secondary-soft);
    border-radius: var(--pm-radius-pill);

    &--selected {
      color: var(--pm-color-secondary-strong);
      background: var(--pm-color-secondary-selected);
    }

    &--loading {
      opacity: 0.64;
    }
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
    display: block;
  }
}
</style>
