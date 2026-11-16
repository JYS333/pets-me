<template>
  <pm-footer>
    <view v-if="isOwner" class="pet-detail-footer__actions">
      <view class="pet-detail-footer__action">
        <pm-button
          class="pet-detail-footer__button"
          variant="danger"
          block
          aria-label="删除这个个宠空间"
          @click="emit('delete')"
        >
          <pm-icon name="delete" :size="28" />
          <text>删除</text>
        </pm-button>
      </view>
      <view class="pet-detail-footer__action">
        <pm-button
          class="pet-detail-footer__button"
          block
          aria-label="编辑宠物档案"
          @click="emit('edit')"
        >
          <pm-icon name="edit" :size="28" />
          <text>编辑</text>
        </pm-button>
      </view>
    </view>

    <view v-else class="pet-detail-footer__action">
      <pm-button
        class="pet-detail-footer__button"
        :style="isLiked
          ? {
            '--pm-button-background': 'var(--pm-color-primary-selected)',
            '--pm-button-color': 'var(--pm-color-primary-strong)',
          }
          : undefined"
        block
        :loading="isLikeSubmitting"
        :aria-label="isLiked ? '取消点赞' : '点赞'"
        @click="emit('like')"
      >
        <pm-icon name="unlike" :size="34" />
        <text>{{ isLiked ? '已喜欢' : '喜欢它' }}</text>
      </pm-button>
    </view>
  </pm-footer>
</template>

<script setup>
defineProps({
  isOwner: Boolean,
  isLiked: Boolean,
  isLikeSubmitting: Boolean,
})

const emit = defineEmits(['delete', 'edit', 'like'])
</script>

<style lang="scss" scoped>
.pet-detail-footer {
  &__actions {
    display: flex;
    width: 100%;
    gap: var(--pm-space-3);
  }

  &__action {
    min-width: 0;
    flex: 1;
  }

  &__button {
    width: 100%;

    text {
      font-size: 28rpx;
    }
  }
}
</style>
