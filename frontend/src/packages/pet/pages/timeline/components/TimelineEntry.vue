<template>
  <view
    class="timeline-entry"
    :class="[
      careTypeClass,
      {
        'timeline-entry--right': index % 2 === 1,
        'timeline-entry--care': event.origin === 'care',
      },
    ]"
  >
    <view
      class="timeline-entry__card"
      aria-role="button"
      :aria-label="`查看记录：${displayTitle}`"
      hover-class="timeline-entry__card--pressed"
      @tap="emit('open', event)"
    >
      <view
        v-if="spacetimeAvailable"
        class="timeline-entry__spacetime"
        aria-role="button"
        :aria-label="`查看这条记录所在的错位时空，共 ${event.spacetimeVisibleCount} 条`"
        @tap.stop="emit('open-spacetime', event)"
      >
        <pm-icon name="flower" :size="18" />
        <text>错位时空</text>
      </view>
      <view
        v-if="event.origin === 'care'"
        class="timeline-entry__source"
      >
        <pm-icon :name="sourceIcon" :size="18" />
        <text>{{ sourceLabel }}</text>
      </view>
      <text
        class="timeline-entry__title"
        :class="{
          'timeline-entry__title--with-source':
            event.origin === 'care' || spacetimeAvailable,
        }"
      >
        {{ displayTitle }}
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
          :image-label="displayTitle"
        />
      </view>
      <view v-if="showAttribution" class="timeline-entry__footer">
        <text class="timeline-entry__visibility">{{ visibilityLabel }}</text>
        <view class="timeline-entry__editor">
          <pm-icon name="edit" :size="17" />
          <text>{{ editorName }}</text>
        </view>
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
  getTimelineCareTypeClass,
  getTimelineSourceIcon,
  getTimelineSourceLabel,
  hasTimelineSpacetime,
  timelineTitle,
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
  showAttribution: Boolean,
})

const emit = defineEmits(['open', 'open-spacetime'])

const displayTitle = computed(() => timelineTitle(props.event))
const spacetimeAvailable = computed(() =>
  hasTimelineSpacetime(props.event),
)
const sourceLabel = computed(() => getTimelineSourceLabel(props.event))
const sourceIcon = computed(() => getTimelineSourceIcon(props.event))
const careTypeClass = computed(() => getTimelineCareTypeClass(props.event))
const visibilityLabel = computed(() =>
  props.event.visibility === 'public' ? '公开' : '私密',
)
const editorName = computed(
  () =>
    props.event.updatedBy?.nickname ||
    props.event.createdBy?.nickname ||
    '养护人',
)
const dateText = computed(() => timelineDateText(props.event))
</script>

<style lang="scss" scoped>
@import './timeline-entry.scss';
</style>
