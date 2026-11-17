<template>
  <view
    v-if="profile || canTest"
    class="pet-mbti-card"
    aria-role="button"
    :aria-label="profile ? `查看${petName}的性格画像` : `为${petName}测试性格`"
    @tap="emit(profile ? 'result' : 'test')"
  >
    <view class="pet-mbti-card__copy">
      <text class="pet-mbti-card__eyebrow">PET PERSONALITY</text>
      <template v-if="profile">
        <view class="pet-mbti-card__title-row">
          <text class="pet-mbti-card__code">{{ profile.typeCode }}</text>
          <text class="pet-mbti-card__name">{{ profile.typeName }}</text>
        </view>
        <text class="pet-mbti-card__meta">
          更新于 {{ formatDate(profile.testedAt, 'YYYY.MM.DD') }}
        </text>
      </template>
      <template v-else>
        <text class="pet-mbti-card__title">测一测它的性格</text>
        <text class="pet-mbti-card__meta">
          16 道行为题，生成专属性格画像
        </text>
      </template>
    </view>
    <view class="pet-mbti-card__action">
      <text>{{ profile ? '查看画像' : '开始测试' }}</text>
      <pm-icon name="arrow-left" :size="18" :rotate="180" />
    </view>
  </view>
</template>

<script setup>
import { formatDate } from '@/utils/format'

defineProps({
  petName: {
    type: String,
    default: '',
  },
  profile: {
    type: Object,
    default: null,
  },
  canTest: Boolean,
})

const emit = defineEmits(['test', 'result'])
</script>

<style lang="scss" scoped>
.pet-mbti-card {
  display: flex;
  min-height: 196rpx;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--pm-space-4);
  margin-top: var(--pm-space-5);
  padding: var(--pm-space-5);
  color: var(--pm-color-text);
  background: var(--pm-color-primary-soft);
  border-radius: var(--pm-radius-lg);

  &:active {
    opacity: 0.74;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
  }

  &__eyebrow {
    color: var(--pm-color-primary-strong);
    font-size: var(--pm-font-size-eyebrow);
    font-weight: 650;
    letter-spacing: 2rpx;
  }

  &__title-row {
    display: flex;
    min-width: 0;
    align-items: baseline;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-2);
  }

  &__code {
    color: var(--pm-color-primary-strong);
    font-family: Georgia, serif;
    font-size: 40rpx;
    font-weight: 600;
    line-height: 1;
  }

  &__name,
  &__title {
    margin-top: var(--pm-space-2);
    font-size: var(--pm-font-size-control);
    font-weight: 720;
    line-height: 36rpx;
  }

  &__name {
    margin-top: 0;
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-caption);
  }

  &__meta {
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.55;
  }

  &__action {
    display: flex;
    align-items: center;
    align-self: flex-start;
    flex: 0 0 auto;
    gap: 2rpx;
    color: var(--pm-color-primary-strong);
    font-size: 22rpx;
    font-weight: 650;
    line-height: 24rpx;
  }
}
</style>
