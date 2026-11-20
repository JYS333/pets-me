<template>
  <view class="image-picker">
    <view
      v-for="(image, index) in modelValue"
      :key="image.tempFilePath || image.url"
      class="image-picker__item"
    >
      <view class="image-picker__preview" @tap="preview(index)">
        <pm-image
          :src="image.tempFilePath || image.url"
          width="100%"
          height="100%"
          :radius="20"
          :image-label="`已选图片 ${index + 1}`"
          :retryable="false"
        />
      </view>
      <view
        class="image-picker__remove"
        aria-role="button"
        aria-label="删除这张图片"
        @tap.stop="remove(index)"
      >
        <view class="image-picker__remove-mark">
          <pm-icon
            name="close"
            :size="30"
            color="var(--pm-color-surface-raised)"
          />
        </view>
      </view>
    </view>

    <view
      v-if="modelValue.length < max"
      class="image-picker__add"
      :class="{ 'image-picker__add--disabled': disabled || isPicking }"
      aria-role="button"
      :aria-label="isPicking ? '正在加载图片' : '添加图片'"
      @tap="addImages"
    >
      <pm-loading v-if="isPicking" :size="34" text="加载中" />
      <template v-else>
        <pm-icon
          name="camera"
          :size="38"
          color="var(--pm-color-secondary)"
        />
        <text class="image-picker__add-label">添加照片</text>
      </template>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import {
  chooseImages,
  prepareImages,
} from '@/utils/media'

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => [],
  },
  max: {
    type: Number,
    default: 9,
  },
  disabled: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:modelValue'])
const isPicking = ref(false)

async function addImages() {
  if (props.disabled || isPicking.value) return
  const remaining = props.max - props.modelValue.length
  if (remaining <= 0) return

  isPicking.value = true
  try {
    const selected = await chooseImages({ count: remaining })
    const compressed = await prepareImages(selected, {
      count: remaining,
    })
    emit('update:modelValue', [...props.modelValue, ...compressed])
  } catch (error) {
    if (!String(error?.errMsg || '').includes('cancel')) {
      uni.$showToast(error?.message || '图片选择失败')
    }
  } finally {
    isPicking.value = false
  }
}

function remove(index) {
  emit(
    'update:modelValue',
    props.modelValue.filter((_, itemIndex) => itemIndex !== index),
  )
}

function preview(index) {
  const urls = props.modelValue.map(image => image.tempFilePath || image.url)
  uni.previewImage({
    current: urls[index],
    urls,
  })
}
</script>

<style lang="scss" scoped>
.image-picker {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--pm-space-3);
  width: 100%;

  &__item,
  &__add {
    position: relative;
    aspect-ratio: 1;
    overflow: hidden;
    border-radius: var(--pm-radius-md);
  }

  &__preview {
    width: 100%;
    height: 100%;
  }

  &__remove {
    position: absolute;
    top: 0;
    right: 0;
    display: flex;
    width: 88rpx;
    height: 88rpx;
    align-items: center;
    justify-content: center;
  }

  &__remove-mark {
    display: flex;
    width: 52rpx;
    height: 52rpx;
    align-items: center;
    justify-content: center;
    color: var(--pm-color-surface-raised);
    background: var(--pm-mask);
    border-radius: 50%;
  }

  &__add {
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    gap: 6rpx;
    color: var(--pm-color-text-secondary);
    background: var(--pm-color-surface-muted);

    &--disabled {
      opacity: 0.55;
    }
  }

  &__add-label {
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-caption);
  }
}
</style>
