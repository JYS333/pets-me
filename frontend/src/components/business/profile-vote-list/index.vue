<template>
  <view class="profile-vote-list">
    <view
      v-for="item in items"
      :key="item.id"
      class="profile-vote-row"
      aria-role="button"
      :aria-label="`查看投票：${item.vote.question}`"
      hover-class="profile-vote-row--pressed"
      @tap="emit('open', item)"
      @longpress="emit('longpress', item)"
    >
      <view class="profile-vote-row__content">
        <text class="profile-vote-row__question">
          {{ item.vote.question }}
        </text>
        <view class="profile-vote-row__meta">
          <text>{{ item.vote.totalVotes }} 人参与</text>
          <text>{{ item.vote.options.length }} 个选项</text>
          <pm-icon
            v-if="!hasAside(item)"
            class="profile-vote-row__arrow"
            name="arrow-left"
            :size="22"
            :rotate="180"
          />
        </view>
      </view>

      <view v-if="hasAside(item)" class="profile-vote-row__aside">
        <view v-if="voteCoverUrl(item)" class="profile-vote-row__cover">
          <pm-image
            :src="voteCoverUrl(item)"
            width="100%"
            height="100%"
            :radius="20"
            mode="aspectFill"
            :image-label="`${item.vote.question}的配图`"
          />
          <content-review-status
            v-if="showItemReviewStatus(item)"
            class="profile-vote-row__status-overlay"
            :status="item.reviewStatus"
          />
        </view>
        <content-review-status
          v-else-if="showItemReviewStatus(item)"
          class="profile-vote-row__status-only"
          :status="item.reviewStatus"
        />
      </view>
    </view>
  </view>
</template>

<script setup>
import ContentReviewStatus from '@/components/business/content-review-status/index.vue'

const props = defineProps({
  items: {
    type: Array,
    default: () => [],
  },
  showReviewStatus: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['open', 'longpress'])

function voteCoverUrl(item) {
  return item.vote?.images?.[0]?.url || ''
}

function showItemReviewStatus(item) {
  return props.showReviewStatus && item.reviewStatus !== 'published'
}

function hasAside(item) {
  return Boolean(voteCoverUrl(item) || showItemReviewStatus(item))
}
</script>

<style lang="scss" scoped>
.profile-vote-list {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);
}

.profile-vote-row {
  display: flex;
  align-items: flex-start;
  gap: var(--pm-space-3);
  overflow: hidden;
  padding: var(--pm-space-4);
  background: var(--pm-color-surface);
  border-radius: var(--pm-radius-md);
  transition:
    background-color var(--pm-duration-fast) ease,
    transform var(--pm-duration-fast) ease;

  &--pressed {
    background: var(--pm-color-surface-muted);
    transform: scale(0.994);
  }

  &__content {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
  }

  &__question {
    overflow: hidden;
    display: block;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.6;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__meta {
    display: flex;
    align-items: center;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__arrow {
    margin-left: auto;
  }

  &__aside {
    display: flex;
    width: 132rpx;
    min-width: 132rpx;
    align-items: flex-start;
    justify-content: flex-end;
    flex: 0 0 132rpx;
  }

  &__cover {
    position: relative;
    width: 132rpx;
    height: 132rpx;
    min-width: 132rpx;
    flex-shrink: 0;
    overflow: hidden;
    border-radius: 20rpx;
  }

  &__status-overlay {
    position: absolute;
    top: var(--pm-space-1);
    left: var(--pm-space-1);
  }

  &__status-only {
    align-self: flex-start;
  }
}
</style>
