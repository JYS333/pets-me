<template>
  <pm-footer>
    <template v-if="footerMode === 'next'">
      <view class="pet-edit-footer__primary">
        <pm-button
          block
          icon="arrow-left"
          :icon-rotate="180"
          @click="emit('next')"
        >
          下一步 · 填写档案
        </pm-button>
      </view>
    </template>
    <template v-else-if="footerMode === 'create'">
      <pm-button
        class="pet-edit-footer__back"
        variant="ghost"
        block
        icon="arrow-left"
        :disabled="isSubmitting"
        @click="emit('previous')"
      >
        上一步
      </pm-button>
      <view class="pet-edit-footer__submit">
        <pm-button
          block
          icon="paw"
          :loading="isSubmitting"
          @click="emit('submit')"
        >
          完成新增
        </pm-button>
      </view>
    </template>
    <view v-else class="pet-edit-footer__primary">
      <pm-button
        block
        icon="checked"
        :loading="isSubmitting"
        @click="emit('submit')"
      >
        保存档案
      </pm-button>
    </view>
  </pm-footer>
</template>

<script setup>
defineProps({
  footerMode: {
    type: String,
    default: 'save',
  },
  isSubmitting: Boolean,
})

const emit = defineEmits(['next', 'previous', 'submit'])
</script>

<style lang="scss" scoped>
.pet-edit-footer {
  &__primary {
    width: 100%;
    min-width: 0;
    flex: 1;
  }

  &__back {
    width: 220rpx;
    min-width: 220rpx;
    flex: 0 0 220rpx;
  }

  &__submit {
    min-width: 0;
    flex: 1;
  }
}
</style>
