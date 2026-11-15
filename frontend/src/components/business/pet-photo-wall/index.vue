<template>
  <view
    class="pet-photo-wall"
    :style="wallStyle"
    aria-label="不按时间分组的宠物照片墙"
  >
    <view
      v-for="cell in cells"
      :key="cell.area"
      class="pet-photo-wall__tile"
      :class="{ 'pet-photo-wall__tile--schematic': schematic }"
      :style="cellStyle(cell)"
      :aria-role="schematic ? undefined : 'button'"
      :aria-label="tileLabel(cell)"
      @tap="handleTileTap(cell)"
    >
      <template v-if="!schematic">
        <view
          v-if="isSingleMode && singlePhoto"
          class="pet-photo-wall__crop"
          :style="singleCropStyle(cell)"
        >
          <pm-image
            :src="singlePhoto.url || singlePhoto.tempFilePath"
            width="100%"
            height="100%"
            :radius="0"
            mode="aspectFill"
            :image-label="`${imageLabel}照片墙切割片段`"
            :retryable="true"
          />
        </view>
        <pm-image
          v-else-if="cellPhoto(cell)"
          :src="cellPhoto(cell).url || cellPhoto(cell).tempFilePath"
          width="100%"
          height="100%"
          :radius="0"
          mode="aspectFill"
          :image-label="`${imageLabel}第 ${cell.index + 1} 张照片`"
          :retryable="true"
        />
        <view v-else class="pet-photo-wall__empty" aria-hidden="true">
          <pm-icon name="image" :size="38" />
          <text>待添加</text>
        </view>

        <text v-if="editing" class="pet-photo-wall__index">
          {{ cell.index + 1 }}
        </text>
        <text
          v-if="!editing && coverId === cellPhoto(cell)?.id"
          class="pet-photo-wall__cover"
        >
          空间封面
        </text>
      </template>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { buildLayoutCells, getPetWallLayout } from './layouts'

const props = defineProps({
  photos: { type: Array, default: () => [] },
  wall: { type: Object, default: () => ({}) },
  editing: { type: Boolean, default: false },
  schematic: { type: Boolean, default: false },
  coverId: { type: String, default: '' },
  imageLabel: { type: String, default: '宠物' },
})

const emit = defineEmits(['preview'])
const layout = computed(() => getPetWallLayout(props.wall?.layoutId))
const cells = computed(() => buildLayoutCells(layout.value))
const isSingleMode = computed(() => props.wall?.mode === 'single')
const photoMap = computed(
  () => new Map(props.photos.map(photo => [photo.id, photo])),
)
const singlePhoto = computed(() => photoMap.value.get(props.wall?.singlePhotoId))
const wallStyle = computed(() => ({
  aspectRatio: `${layout.value.ratio[0]} / ${layout.value.ratio[1]}`,
  gridTemplateColumns: `repeat(${layout.value.columns}, minmax(0, 1fr))`,
  gridTemplateRows: `repeat(${layout.value.rowCount}, minmax(0, 1fr))`,
  gap: '6rpx',
}))

function cellPhoto(cell) {
  const photoId = props.wall?.photoIds?.[cell.index]
  return photoId ? photoMap.value.get(photoId) || null : null
}

function cellStyle(cell) {
  return {
    gridColumn: `${cell.column} / span ${cell.columnSpan}`,
    gridRow: `${cell.row} / span ${cell.rowSpan}`,
  }
}

/**
 * 每个窗口承载整张图的一段位置；窗口裁切后只显示对应切片。
 */
function singleCropStyle(cell) {
  return {
    width: `${(layout.value.columns / cell.columnSpan) * 100}%`,
    height: `${(layout.value.rowCount / cell.rowSpan) * 100}%`,
    left: `${(-(cell.column - 1) / cell.columnSpan) * 100}%`,
    top: `${(-(cell.row - 1) / cell.rowSpan) * 100}%`,
  }
}

function tileLabel(cell) {
  if (props.schematic) return `第 ${cell.index + 1} 个宫格`
  return `查看第 ${cell.index + 1} 张宠物照片`
}

function handleTileTap(cell) {
  if (props.schematic) return
  emit('preview', {
    index: cell.index,
    photo: isSingleMode.value ? singlePhoto.value : cellPhoto(cell),
  })
}
</script>

<style lang="scss" scoped>
.pet-photo-wall {
  position: relative;
  display: grid;
  width: 100%;
  overflow: hidden;

  &__tile {
    position: relative;
    min-width: 0;
    min-height: 0;
    overflow: hidden;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-sm);

    &--schematic {
      background: var(--pm-color-surface);
      border-radius: var(--pm-radius-tag);
    }
  }

  &__crop {
    position: absolute;
    overflow: hidden;
  }

  &__empty {
    display: flex;
    width: 100%;
    height: 100%;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    gap: 8rpx;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    background: var(--pm-color-surface-muted);
  }

  &__index,
  &__cover {
    position: absolute;
    right: 10rpx;
    bottom: 10rpx;
    padding: 4rpx 12rpx;
    color: var(--pm-color-text);
    font-size: 20rpx;
    background: var(--pm-color-surface);
    border-radius: var(--pm-radius-tag);
  }

  &__index {
    width: 38rpx;
    height: 38rpx;
    padding: 0;
    font-family: Georgia, serif;
    line-height: 38rpx;
    text-align: center;
  }
}
</style>
