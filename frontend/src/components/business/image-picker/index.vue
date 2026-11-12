<template>
  <view class="image-picker">
    <view
      v-for="(image, index) in modelValue"
      :key="image.tempFilePath"
      class="image-picker__item"
    >
      <view class="image-picker__preview" @tap="preview(index)">
        <pm-image
          :src="image.tempFilePath"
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
        ×
      </view>
    </view>

    <view
      v-if="modelValue.length < max"
      class="image-picker__add"
      :class="{ 'image-picker__add--disabled': disabled || isPicking }"
      aria-role="button"
      aria-label="添加图片"
      @tap="addImages"
    >
      <pm-loading v-if="isPicking" :size="34" />
      <template v-else>
        <view class="image-picker__plus" aria-hidden="true">+</view>
        <text class="image-picker__count">
          {{ modelValue.length }}/{{ max }}
        </text>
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
  uni.previewImage({
    current: props.modelValue[index]?.tempFilePath,
    urls: props.modelValue.map(image => image.tempFilePath),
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
    height: 196rpx;
    overflow: hidden;
    border-radius: var(--pm-radius-md);
  }

  &__preview {
    width: 100%;
    height: 100%;
  }

  &__remove {
    position: absolute;
    top: 4rpx;
    right: 4rpx;
    display: flex;
    width: 64rpx;
    height: 64rpx;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 34rpx;
    line-height: 1;
    background: rgba(46, 41, 37, 0.66);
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
    border: 2rpx dashed var(--pm-color-border);

    &--disabled {
      opacity: 0.55;
    }
  }

  &__plus {
    font-size: 50rpx;
    font-weight: 300;
    line-height: 1;
  }

  &__count {
    font-size: 21rpx;
  }
}
</style>
