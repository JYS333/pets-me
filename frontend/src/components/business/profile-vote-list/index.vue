<template>
  <view class="profile-vote-list">
    <view
      v-for="item in items"
      :key="item.id"
      class="profile-vote-row"
      :class="
        showReviewStatus
          ? `profile-vote-row--${reviewStatusModifier(item.reviewStatus)}`
          : ''
      "
      aria-role="button"
      :aria-label="`查看投票：${item.vote.question}`"
      hover-class="profile-vote-row--pressed"
      @tap="emit('open', item)"
      @longpress="emit('longpress', item)"
    >
      <view class="profile-vote-row__heading">
        <text class="profile-vote-row__question">
          {{ item.vote.question }}
        </text>
        <view
          v-if="showReviewStatus && reviewStatusLabel(item.reviewStatus)"
          class="profile-vote-row__status"
        >
          <view class="profile-vote-row__status-dot" aria-hidden="true" />
          <text>{{ reviewStatusLabel(item.reviewStatus) }}</text>
        </view>
      </view>
      <view class="profile-vote-row__meta">
        <text>{{ item.vote.totalVotes }} 人参与</text>
        <text>{{ item.vote.options.length }} 个选项</text>
        <pm-icon
          class="profile-vote-row__arrow"
          name="arrow-left"
          :size="22"
          :rotate="180"
        />
      </view>
    </view>
  </view>
</template>

<script setup>
defineProps({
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

const REVIEW_STATUS_LABELS = {
  draft: '草稿',
  pending: '审核中',
  published: '已发布',
  rejected: '已驳回',
}

function reviewStatusLabel(status) {
  return REVIEW_STATUS_LABELS[status] || ''
}

function reviewStatusModifier(status) {
  return REVIEW_STATUS_LABELS[status] ? status : 'default'
}
</script>

<style lang="scss" scoped>
.profile-vote-list {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);
}

.profile-vote-row {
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

  &--pending {
    background: linear-gradient(
      135deg,
      var(--pm-color-primary-soft) 0%,
      var(--pm-color-surface) 58%
    );
  }

  &--rejected {
    background: linear-gradient(
      135deg,
      var(--pm-color-danger-soft) 0%,
      var(--pm-color-surface) 58%
    );
  }

  &--published {
    background: linear-gradient(
      135deg,
      var(--pm-color-secondary-soft) 0%,
      var(--pm-color-surface) 58%
    );
  }

  &__heading {
    display: flex;
    align-items: flex-start;
    gap: var(--pm-space-3);
  }

  &__question {
    min-width: 0;
    flex: 1;
    overflow: hidden;
    display: block;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.6;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__status {
    display: flex;
    align-items: center;
    gap: 6rpx;
    flex: 0 0 auto;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    font-weight: 650;
    line-height: 1.6;
  }

  &__status-dot {
    width: 10rpx;
    height: 10rpx;
    background: currentColor;
    border-radius: 50%;
  }

  &--pending &__status {
    color: var(--pm-color-primary-strong);
  }

  &--rejected &__status {
    color: var(--pm-color-danger);
  }

  &--published &__status {
    color: var(--pm-color-secondary-strong);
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
}
</style>
