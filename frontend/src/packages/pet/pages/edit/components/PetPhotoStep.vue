<template>
  <view class="pet-photo-step">
    <view class="pet-photo-step__section">
      <view class="pet-photo-step__heading">
        <view class="pet-photo-step__heading-title">
          <text>封面照片</text>
          <text class="pm-required-label">REQUIRED</text>
        </view>
      </view>
      <image-picker
        :model-value="coverImages"
        :max="1"
        @update:model-value="emit('update:coverImages', $event)"
      />
      <text v-if="coverError" class="pet-photo-step__error">
        {{ coverError }}
      </text>
      <text class="pet-photo-step__helper">
        先认识照片里的它，再慢慢补充档案。
      </text>
    </view>

    <view v-if="!isEdit" class="pet-photo-step__section">
      <view class="pet-photo-step__heading">
        <view class="pet-photo-step__heading-title">
          <text>首批照片墙</text>
        </view>
        <text class="pet-photo-step__heading-meta">最多 8 张</text>
      </view>
      <image-picker
        :model-value="initialPhotos"
        :max="8"
        @update:model-value="emit('update:initialPhotos', $event)"
      />
      <text class="pet-photo-step__helper">
        这些照片会直接放进个宠空间的公开照片墙。
      </text>
    </view>
  </view>
</template>

<script setup>
import ImagePicker from '@/components/business/image-picker/index.vue'

defineProps({
  coverImages: {
    type: Array,
    default: () => [],
  },
  initialPhotos: {
    type: Array,
    default: () => [],
  },
  coverError: {
    type: String,
    default: '',
  },
  isEdit: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits([
  'update:coverImages',
  'update:initialPhotos',
])
</script>

<style lang="scss" scoped>
.pet-photo-step {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-7);

  &__section {
    display: flex;
    flex-direction: column;
  }

  &__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-heading);
    font-weight: 680;
  }

  &__heading-title {
    display: inline-flex;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__heading-meta {
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    font-weight: 500;
    white-space: nowrap;
  }

  &__helper {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.65;
  }

  &__error {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-danger);
    font-size: 22rpx;
    line-height: 1.55;
  }
}
</style>
