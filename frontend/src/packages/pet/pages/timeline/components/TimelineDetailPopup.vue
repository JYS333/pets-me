<template>
  <pm-popup
    :model-value="modelValue"
    max-height="80vh"
    title="这段小日常"
    aria-label="时间线记录详情"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view v-if="event" class="timeline-detail">
      <view class="timeline-detail__source">
        <pm-icon
          :name="sourceIcon"
          :size="22"
        />
        <text>{{ sourceLabel }}</text>
      </view>
      <view class="timeline-detail__title-row">
        <text class="timeline-detail__title pm-type-title">{{ displayTitle }}</text>
        <view
          v-if="canAddSpacetime"
          class="timeline-detail__spacetime-action"
          aria-role="button"
          aria-label="新增错位时空图"
          hover-class="timeline-detail__spacetime-action--pressed"
          @tap="emit('add-spacetime', event)"
        >
          <pm-icon name="edit" :size="22" />
          <text class="timeline-detail__spacetime-label">新增错位时空图</text>
        </view>
      </view>
      <text class="timeline-detail__time">
        {{ formattedTime }} · {{ petName }}
      </text>
      <text
        v-if="event.body"
        class="timeline-detail__body pm-type-body-relaxed"
      >
        {{ event.body }}
      </text>

      <view v-if="event.photos?.length" class="timeline-detail__photos">
        <pm-image
          v-for="(photo, index) in event.photos"
          :key="photo"
          class="timeline-detail__photo"
          :src="photo"
          width="100%"
          height="320rpx"
          :radius="24"
          :image-label="`${displayTitle}的第 ${index + 1} 张照片`"
          @tap="previewPhoto(index)"
        />
      </view>

      <view v-if="showAttribution" class="timeline-detail__attribution">
        <text>原撰写人：{{ event.createdBy?.nickname || '养护人' }}</text>
        <text>
          最后更新：{{ event.updatedBy?.nickname || '养护人' }}
          · {{ formattedUpdatedAt }}
        </text>
        <text>
          单条可见性：{{ event.visibility === 'public' ? '公开' : '私密' }}
        </text>
      </view>

      <view class="timeline-detail__note">
        <pm-icon name="calendar" :size="24" />
        <text>
          {{ event.origin === 'care'
            ? '自动来自已完成的照顾记录'
            : showAttribution
              ? '由养护人亲手写下'
              : '一段被认真记下的日常' }}
        </text>
      </view>
    </view>

    <template v-if="canManage && event" #footer>
      <view class="timeline-detail__actions">
        <view class="timeline-detail__actions-row">
          <view class="timeline-detail__action">
            <pm-button
              block
              variant="ghost"
              :icon="event.origin === 'care' ? sourceIcon : 'delete'"
              :style="{
                '--pm-button-color': 'var(--pm-color-danger)',
                '--pm-button-background': 'var(--pm-color-danger-soft)',
              }"
              @click="removeOrManage"
            >
              <text>{{ removeLabel }}</text>
            </pm-button>
          </view>
          <view class="timeline-detail__action">
            <pm-button block icon="edit" @click="emit('edit', event)">
              <text>重新编辑</text>
            </pm-button>
          </view>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { computed } from 'vue'
import { formatDate } from '@/utils/format'
import {
  getCareManageLabel,
  getTimelineSourceIcon,
  getTimelineSourceLabel,
  timelineTitle,
} from '../timelineModel'

const props = defineProps({
  modelValue: Boolean,
  event: {
    type: Object,
    default: null,
  },
  petName: {
    type: String,
    default: '',
  },
  canManage: Boolean,
  showAttribution: Boolean,
})

const emit = defineEmits([
  'update:modelValue',
  'add-spacetime',
  'edit',
  'remove',
  'manage',
])

const displayTitle = computed(() => timelineTitle(props.event))
const sourceLabel = computed(() => getTimelineSourceLabel(props.event))
const sourceIcon = computed(() => getTimelineSourceIcon(props.event))
const formattedTime = computed(() =>
  formatDate(props.event?.occurredAt, 'YYYY.MM.DD HH:mm'),
)
const formattedUpdatedAt = computed(() =>
  formatDate(props.event?.updatedAt, 'YYYY.MM.DD HH:mm'),
)
const removeLabel = computed(() =>
  props.event?.origin === 'care'
    ? getCareManageLabel(props.event)
    : '删除',
)
const canAddSpacetime = computed(
  () => props.canManage && props.event?.origin === 'manual',
)

function removeOrManage() {
  if (props.event?.origin === 'care') {
    emit('manage', props.event)
    return
  }
  emit('remove', props.event)
}

function previewPhoto(index) {
  if (!props.event?.photos?.length) return
  uni.previewImage({
    current: props.event.photos[index],
    urls: props.event.photos,
  })
}
</script>

<style lang="scss" scoped>
.timeline-detail {
  min-height: 46vh;
  padding-bottom: var(--pm-space-5);

  &__source {
    display: flex;
    align-items: center;
    gap: var(--pm-space-1);
    color: var(--pm-color-primary-strong);
    font-size: 22rpx;
    font-weight: 650;
  }

  &__title-row {
    display: flex;
    align-items: center;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-3);
  }

  &__title {
    display: block;
    min-width: 0;
    flex: 1;
    color: var(--pm-color-text);
    font-weight: 700;
  }

  &__spacetime-action {
    display: inline-flex;
    min-height: 88rpx;
    align-items: center;
    flex: 0 0 auto;
    gap: 6rpx;
    color: var(--pm-color-primary-strong);
    font-size: 22rpx;
    font-weight: 650;
    line-height: 1.4;
    transition: opacity var(--pm-duration-fast) ease;

    &--pressed {
      opacity: 0.65;
    }
  }

  &__spacetime-label {
    padding-bottom: 2rpx;
    border-bottom: 1rpx solid currentColor;
  }

  &__time {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }

  &__body {
    display: block;
    margin-top: var(--pm-space-4);
    color: var(--pm-color-text-secondary);
    white-space: pre-line;
  }

  &__photos {
    display: flex;
    margin-top: var(--pm-space-5);
    flex-direction: column;
    gap: var(--pm-space-3);
  }

  &__photo {
    width: 100%;
  }

  &__note {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-5);
    padding: var(--pm-space-3);
    color: var(--pm-color-secondary-strong);
    font-size: 22rpx;
    line-height: 1.6;
    background: var(--pm-color-secondary-soft);
    border-radius: var(--pm-radius-md);
  }

  &__attribution {
    display: flex;
    margin-top: var(--pm-space-4);
    padding: var(--pm-space-3);
    flex-direction: column;
    gap: 4rpx;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    line-height: 1.6;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);
  }

  &__actions {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
  }

  &__actions-row {
    display: flex;
    gap: var(--pm-space-3);
  }

  &__action {
    min-width: 0;
    flex: 1;
  }

  pm-button text {
    font-size: 26rpx;
  }
}
</style>
