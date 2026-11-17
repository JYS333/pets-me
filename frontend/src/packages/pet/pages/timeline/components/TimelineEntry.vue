<template>
  <view
    class="timeline-entry"
    :class="{
      'timeline-entry--right': index % 2 === 1,
      'timeline-entry--care': event.origin === 'care',
    }"
  >
    <view
      class="timeline-entry__card"
      aria-role="button"
      :aria-label="`查看记录：${event.title}`"
      hover-class="timeline-entry__card--pressed"
      @tap="emit('open', event)"
    >
      <view
        v-if="event.origin === 'care'"
        class="timeline-entry__source"
      >
        <pm-icon :name="sourceIcon" :size="18" />
        <text>{{ sourceLabel }}</text>
      </view>
      <text
        class="timeline-entry__title"
        :class="{ 'timeline-entry__title--with-source': event.origin === 'care' }"
      >
        {{ event.title }}
      </text>
      <text v-if="event.body" class="timeline-entry__body">
        {{ event.body }}
      </text>
      <view v-if="event.photos?.[0]" class="timeline-entry__photo">
        <pm-image
          :src="event.photos[0]"
          width="100%"
          height="100%"
          :radius="16"
          :image-label="event.title"
          :retryable="true"
        />
      </view>
    </view>

    <view class="timeline-entry__dot" aria-hidden="true">
      <view class="timeline-entry__branch" />
    </view>

    <view class="timeline-entry__date">
      <text class="timeline-entry__date-value">{{ dateText.date }}</text>
      <text class="timeline-entry__time">{{ dateText.time }}</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import {
  getTimelineSourceLabel,
  timelineDateText,
} from '../timelineModel'

const props = defineProps({
  event: {
    type: Object,
    required: true,
  },
  index: {
    type: Number,
    default: 0,
  },
})

const emit = defineEmits(['open'])

const sourceLabel = computed(() => getTimelineSourceLabel(props.event))
const sourceIcon = computed(() => 'vaccine')
const dateText = computed(() => timelineDateText(props.event))
</script>

<style lang="scss" scoped>
.timeline-entry {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 38rpx minmax(0, 1fr);
  padding-bottom: var(--pm-space-4);

  &__card {
    grid-column: 1;
    grid-row: 1;
    min-width: 0;
    padding: var(--pm-space-3);
    color: var(--pm-color-text);
    background: var(--pm-color-surface);
    border-radius: 8rpx var(--pm-radius-md) var(--pm-radius-md) var(--pm-radius-md);
    transition:
      opacity var(--pm-duration-fast) ease,
      transform var(--pm-duration-fast) ease;
  }

  &--care &__card {
    background: var(--pm-color-secondary-soft);
    border-radius: var(--pm-radius-md);
  }

  &--right &__card {
    grid-column: 3;
  }

  &__card--pressed {
    opacity: 0.78;
    transform: scale(0.985);
  }

  &__source {
    display: flex;
    align-items: center;
    gap: 6rpx;
    color: var(--pm-color-secondary-strong);
    font-size: 20rpx;
    line-height: 1.4;
  }

  &--care &__source {
    color: var(--pm-color-secondary-strong);
  }

  &:not(.timeline-entry--care) &__source {
    color: var(--pm-color-primary-strong);
  }

  &__title {
    display: -webkit-box;
    overflow: hidden;
    font-size: 26rpx;
    font-weight: 680;
    line-height: 1.5;
    overflow-wrap: anywhere;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
  }

  &__title--with-source {
    margin-top: var(--pm-space-2);
  }

  &__body {
    display: -webkit-box;
    margin-top: var(--pm-space-1);
    overflow: hidden;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    line-height: 1.65;
    overflow-wrap: anywhere;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
  }

  &__photo {
    position: relative;
    width: 100%;
    aspect-ratio: 1;
    margin-top: var(--pm-space-2);
    overflow: hidden;
    border-radius: 16rpx;
  }

  &__dot {
    position: relative;
    z-index: 1;
    display: flex;
    grid-column: 2;
    grid-row: 1;
    height: 56rpx;
    align-items: center;
    justify-content: center;

    &::before {
      width: 12rpx;
      height: 12rpx;
      background: var(--pm-color-secondary);
      border: 8rpx solid var(--pm-color-background);
      border-radius: 50%;
      box-sizing: content-box;
      content: '';
    }
  }

  &:not(.timeline-entry--care) &__dot::before {
    background: var(--pm-color-primary);
  }

  &__branch {
    position: absolute;
    top: 27rpx;
    right: 50%;
    z-index: -1;
    width: 19rpx;
    height: 2rpx;
    background: var(--pm-color-border);
  }

  &--right &__branch {
    right: auto;
    left: 50%;
  }

  &__date {
    display: flex;
    grid-column: 3;
    grid-row: 1;
    padding: 12rpx 0 0 var(--pm-space-3);
    flex-direction: column;
    gap: 2rpx;
  }

  &--right &__date {
    grid-column: 1;
    padding: 12rpx var(--pm-space-3) 0 0;
    align-items: flex-end;
    text-align: right;
  }

  &__date-value {
    color: var(--pm-color-text);
    font-family: Georgia, 'Songti SC', 'STSong', serif;
    font-size: var(--pm-font-size-body);
    line-height: 1.3;
  }

  &__time {
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }
}
</style>
