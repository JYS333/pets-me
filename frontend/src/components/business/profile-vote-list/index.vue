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
      <text class="profile-vote-row__question">
        {{ item.vote.question }}
      </text>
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
})

const emit = defineEmits(['open', 'longpress'])
</script>

<style lang="scss" scoped>
.profile-vote-list {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);
}

.profile-vote-row {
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

  &__question {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.6;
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
