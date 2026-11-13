<template>
  <view
    class="pet-photo-wall"
    aria-label="不按时间分组的宠物照片墙"
  >
    <view
      v-for="(photo, index) in photos"
      :key="photo.id"
      class="pet-photo-wall__tile"
      :class="[photoTileClass(photos, index)]"
      aria-role="button"
      :aria-label="`${managing ? '管理' : '预览'}宠物照片 ${index + 1}`"
      @tap="handleTap(photo, index)"
    >
      <pm-image
        :src="photo.url"
        width="100%"
        height="100%"
        :radius="0"
        mode="aspectFill"
        :image-label="`${imageLabel} 第 ${index + 1} 张照片`"
        :retryable="true"
      />
      <view
        v-if="managing"
        class="pet-photo-wall__manage"
        aria-hidden="true"
      >
        <pm-icon name="more" :size="30" />
      </view>
      <text
        v-if="managing && coverId === photo.id"
        class="pet-photo-wall__cover"
      >
        空间封面
      </text>
    </view>
  </view>
</template>

<script setup>
const props = defineProps({
  photos: {
    type: Array,
    default: () => [],
  },
  managing: {
    type: Boolean,
    default: false,
  },
  coverId: {
    type: String,
    default: '',
  },
  imageLabel: {
    type: String,
    default: '宠物照片',
  },
})

const emit = defineEmits(['preview', 'manage'])

function photoTileClass(photos, index) {
  if (photos.length === 1) return 'pet-photo-wall__tile--solo'
  if (photos.length === 2) {
    return index === 0
      ? 'pet-photo-wall__tile--big'
      : 'pet-photo-wall__tile--tall'
  }
  if (photos.length === 3) {
    return index === 0
      ? 'pet-photo-wall__tile--big'
      : 'pet-photo-wall__tile--small'
  }
  if (photos.length === 4 && index === 3) {
    return 'pet-photo-wall__tile--wide'
  }
  if (index % 5 === 0) return 'pet-photo-wall__tile--big'
  if (index % 5 === 4) return 'pet-photo-wall__tile--wide'
  return 'pet-photo-wall__tile--small'
}

function handleTap(photo, index) {
  emit(props.managing ? 'manage' : 'preview', { photo, index })
}
</script>

<style lang="scss" scoped>
.pet-photo-wall {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  grid-auto-rows: 104rpx;
  grid-auto-flow: dense;
  gap: var(--pm-space-2);

  &__tile {
    position: relative;
    display: block;
    min-width: 0;
    overflow: hidden;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);
    grid-column: span 3;
    grid-row: span 3;

    &--big {
      grid-column: span 4;
      grid-row: span 4;
      border-radius: var(--pm-radius-lg);
    }

    &--small {
      grid-column: span 2;
      grid-row: span 2;
      border-radius: var(--pm-radius-sm);
    }

    &--wide {
      grid-column: span 6;
      grid-row: span 3;
      border-radius: var(--pm-radius-md);
    }

    &--tall {
      grid-column: span 2;
      grid-row: span 4;
      border-radius: var(--pm-radius-sm);
    }

    &--solo {
      grid-column: span 6;
      grid-row: span 6;
      border-radius: var(--pm-radius-lg);
    }
  }

  &__manage {
    position: absolute;
    top: 12rpx;
    right: 12rpx;
    display: flex;
    width: 60rpx;
    height: 60rpx;
    align-items: center;
    justify-content: center;
    color: var(--pm-color-text);
    background: var(--pm-color-surface);
    border-radius: 50%;
  }

  &__cover {
    position: absolute;
    bottom: 12rpx;
    left: 12rpx;
    padding: 4rpx 12rpx;
    color: var(--pm-color-text);
    font-size: 20rpx;
    background: var(--pm-color-surface);
    border-radius: var(--pm-radius-tag);
  }
}
</style>
