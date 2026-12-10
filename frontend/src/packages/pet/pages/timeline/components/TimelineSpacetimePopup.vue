<template>
  <pm-popup
    :model-value="modelValue"
    max-height="82vh"
    title="错位时空"
    aria-label="错位时空整组记录"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view class="spacetime-popup">
      <view v-if="isLoading" class="spacetime-popup__loading">
        <pm-skeleton width="100%" height="220" :radius="24" />
        <pm-skeleton width="100%" height="220" :radius="24" />
        <pm-skeleton width="100%" height="220" :radius="24" />
      </view>

      <pm-empty
        v-else-if="error"
        compact
        title="时空暂时错位"
        :description="error"
      >
        <pm-button icon="retry" @click="emit('retry')">
          重新加载
        </pm-button>
      </pm-empty>

      <pm-empty
        v-else-if="!events.length"
        compact
        title="这里还没有连起来"
        description="继续记录相似场景后，它们会在这里出现在一起。"
      />

      <view v-else class="spacetime-popup__list">
        <view
          v-for="event in events"
          :key="event.id"
          class="spacetime-event"
        >
          <view class="spacetime-event__date">
            <text class="spacetime-event__date-value">
              {{ dateText(event).date }}
            </text>
            <text class="spacetime-event__time">
              {{ dateText(event).time }}
            </text>
          </view>

          <view class="spacetime-event__card">
            <view class="spacetime-event__eyebrow">
              <pm-icon name="flower" :size="18" />
              <text>错位时空记录</text>
            </view>
            <text class="spacetime-event__title">
              {{ timelineTitle(event) }}
            </text>
            <text v-if="event.body" class="spacetime-event__body">
              {{ event.body }}
            </text>

            <view
              v-if="event.photos?.length"
              class="spacetime-event__photos"
              :class="{
                'spacetime-event__photos--single': event.photos.length === 1,
              }"
            >
              <view
                v-for="(photo, photoIndex) in event.photos"
                :key="photo"
                class="spacetime-event__photo"
                @tap="previewPhoto(event, photoIndex)"
              >
                <pm-image
                  :src="photo"
                  width="100%"
                  height="100%"
                  :radius="16"
                  :image-label="`${timelineTitle(event)}的第 ${photoIndex + 1} 张照片`"
                />
              </view>
            </view>

            <text
              v-if="showAttribution"
              class="spacetime-event__author"
            >
              {{ authorName(event) }}
            </text>
          </view>
        </view>
      </view>
    </view>
  </pm-popup>
</template>

<script setup>
import { timelineDateText, timelineTitle } from '../timelineModel'

defineProps({
  modelValue: Boolean,
  events: {
    type: Array,
    default: () => [],
  },
  isLoading: Boolean,
  error: {
    type: String,
    default: '',
  },
  showAttribution: Boolean,
})

const emit = defineEmits(['update:modelValue', 'retry'])

function dateText(event) {
  return timelineDateText(event)
}

function authorName(event) {
  return (
    event?.updatedBy?.nickname ||
    event?.createdBy?.nickname ||
    '养护人'
  )
}

function previewPhoto(event, index) {
  if (!event?.photos?.length) return
  uni.previewImage({
    current: event.photos[index],
    urls: event.photos,
  })
}
</script>

<style lang="scss" scoped>
@import './spacetime-popup.scss';
</style>
