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
        这些照片会进入照片墙，是否公开由下方设置决定。
      </text>
    </view>

    <view class="pet-photo-step__section">
      <view class="pet-photo-step__heading">
        <text>照片墙设置</text>
      </view>
      <view class="pet-photo-step__switch-row">
        <view>
          <text class="pet-photo-step__switch-label">公开照片墙</text>
          <text class="pet-photo-step__switch-hint">
            关闭后仅养护人可见
          </text>
        </view>
        <view class="pet-photo-step__switch-controls">
          <pm-tag
            class="pet-photo-step__switch-status"
            :label="wallPublic ? '公开' : '仅养护人'"
            :tone="wallPublic ? 'highlight' : 'neutral'"
            size="small"
          />
          <pm-switch
            :model-value="wallPublic"
            aria-label="公开照片墙"
            @update:model-value="emit('update:wallPublic', $event)"
          />
        </view>
      </view>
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
  wallPublic: {
    type: Boolean,
    default: true,
  },
})

const emit = defineEmits([
  'update:coverImages',
  'update:initialPhotos',
  'update:wallPublic',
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
    margin-bottom: var(--pm-section-title-gap);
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

  &__switch-row {
    display: flex;
    min-height: var(--pm-control-height);
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-3);
    padding: 0 var(--pm-space-4);
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);
  }

  &__switch-label {
    display: block;
    color: var(--pm-color-text);
    font-size: 25rpx;
    font-weight: 600;
  }

  &__switch-hint {
    display: block;
    margin-top: 2rpx;
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }

  &__switch-controls {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
    flex: 0 0 auto;
  }

  &__switch-status {
    align-self: center;
  }
}
</style>
