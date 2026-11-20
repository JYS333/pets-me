<template>
  <view
    class="care-record-card"
    :class="`care-record-card--${type.value}`"
    :aria-label="`${typeLabel}记录：${record.title}`"
  >
    <view class="care-record-card__actions">
      <view
        class="care-record-card__action"
        aria-role="button"
        :aria-label="`编辑记录：${record.title}`"
        hover-class="care-record-card__action--pressed"
        @tap="emit('edit', record)"
      >
        <pm-icon name="edit" :size="26" />
      </view>
      <view
        class="care-record-card__action"
        aria-role="button"
        :aria-label="`删除记录：${record.title}`"
        hover-class="care-record-card__action--pressed"
        @tap="emit('delete', record)"
      >
        <pm-icon name="delete" :size="26" />
      </view>
    </view>

    <text class="care-record-card__title">{{ record.title }}</text>
    <text class="care-record-card__product">
      {{ record.productName || '未填写产品' }}
    </text>
    <view class="care-record-card__date">
      <text>记录日期</text>
      <text>{{ record.happenedAt || '未设置' }}</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import {
  getCareTypeLabel,
  getCareTypeOption,
} from '../careOptions'

const props = defineProps({
  record: {
    type: Object,
    required: true,
  },
})

const emit = defineEmits(['edit', 'delete'])
const type = computed(() => getCareTypeOption(props.record.type))
const typeLabel = computed(() => getCareTypeLabel(props.record.type))
</script>

<style lang="scss" scoped>
$action-color: #3f3b34;

.care-record-card {
  position: relative;
  padding: var(--pm-space-3);
  border-radius: var(--pm-radius-lg);

  &--vaccine {
    background: var(--pm-care-bg-vaccine);
  }

  &--deworm {
    background: var(--pm-care-bg-deworm);
  }

  &--neuter {
    background: var(--pm-care-bg-neuter);
  }

  &--checkup {
    background: var(--pm-care-bg-checkup);
  }

  &--visit {
    background: var(--pm-care-bg-visit);
  }

  &--grooming {
    background: var(--pm-care-bg-grooming);
  }

  &--medication {
    background: var(--pm-care-bg-medication);
  }

  &--other-treatment {
    background: var(--pm-care-bg-other-treatment);
  }

  &__actions {
    position: absolute;
    top: 0;
    right: var(--pm-space-2);
    display: flex;
    height: 88rpx;
    align-items: center;
  }

  &__action {
    display: flex;
    width: 88rpx;
    height: 88rpx;
    align-items: center;
    justify-content: center;
    color: $action-color;
    transition: opacity var(--pm-duration-fast) ease;

    &--pressed {
      opacity: 0.55;
    }
  }

  &__title {
    display: block;
    padding-right: 168rpx;
    color: var(--pm-color-text);
    font-size: 28rpx;
    font-weight: 680;
    line-height: 1.35;
  }

  &__product {
    display: block;
    margin-top: 4rpx;
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }

  &__date {
    display: flex;
    align-items: baseline;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-2);

    text:first-child {
      color: var(--pm-color-text-muted);
      font-size: 20rpx;
    }

    text:last-child {
      color: var(--pm-color-text);
      font-family: Georgia, 'Songti SC', 'STSong', serif;
      font-size: 26rpx;
    }
  }
}
</style>
