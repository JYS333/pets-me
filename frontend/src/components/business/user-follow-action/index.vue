<template>
  <view v-if="canFollow" class="user-follow-action">
    <pm-button
      class="user-follow-action__button"
      size="compact"
      style="height: 72rpx; padding: 0 28rpx"
      :variant="person.isFollowing ? 'secondary' : 'primary'"
      :loading="isFollowSubmitting"
      :aria-label="followButtonLabel"
      @click="handleFollowAction"
    >
      {{ followButtonLabel }}
    </pm-button>

    <pm-modal
      v-model="isFollowModalVisible"
      title="确认取消关注吗？"
      content="取关后将不再收到TA最新发布的内容"
      confirm-text="确认取关"
      cancel-text="再想想"
      :loading="isFollowSubmitting"
      :cancel-disabled="isFollowSubmitting"
      @confirm="confirmUnfollow"
    />
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { useUserFollowAction } from './useUserFollowAction'

const props = defineProps({
  person: {
    type: Object,
    default: null,
  },
  isSelf: {
    type: Boolean,
    default: false,
  },
})

const person = computed(() => props.person)
const isSelf = computed(() => props.isSelf)

const {
  isFollowModalVisible,
  isFollowSubmitting,
  canFollow,
  followButtonLabel,
  handleFollowAction,
  confirmUnfollow,
} = useUserFollowAction({
  person,
  isSelf,
})
</script>

<style lang="scss" scoped>
.user-follow-action {
  align-self: center;
  flex: 0 0 auto;
}
</style>
