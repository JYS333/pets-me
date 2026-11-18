<template>
  <view
    v-if="profile || canTest"
    class="pet-mbti-card"
    :class="{ 'pet-mbti-card--with-illustration': personalityImage }"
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
      <view class="pet-mbti-card__action">
        <text>{{ profile ? '查看画像' : '开始测试' }}</text>
        <pm-icon name="arrow-left" :size="18" :rotate="180" />
      </view>
    </view>
    <view v-if="personalityImage" class="pet-mbti-card__illustration">
      <pm-image
        :src="personalityImage"
        width="100%"
        height="100%"
        :radius="0"
        mode="aspectFit"
        image-label=""
        error-text="画像暂不可用"
        transparent
      />
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { getMbtiPersonalityImage } from '@/constants/mbtiImages'
import { formatDate } from '@/utils/format'

const props = defineProps({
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
const personalityImage = computed(() =>
  getMbtiPersonalityImage(props.profile?.typeCode),
)
</script>

<style lang="scss" scoped>
.pet-mbti-card {
  position: relative;
  display: flex;
  min-height: 240rpx;
  align-items: center;
  justify-content: space-between;
  gap: var(--pm-space-4);
  margin-top: var(--pm-space-5);
  padding: var(--pm-space-4);
  color: var(--pm-color-text);
  background: var(--pm-color-primary-soft);
  border-radius: var(--pm-radius-lg);
  overflow: hidden;

  &:active {
    opacity: 0.74;
  }

  &--with-illustration {
    min-height: 264rpx;

    .pet-mbti-card__copy {
      padding-right: 216rpx;
    }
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
    min-height: 44rpx;
    align-items: center;
    gap: 2rpx;
    margin-top: auto;
    padding-top: var(--pm-space-2);
    color: var(--pm-color-primary-strong);
    font-size: 22rpx;
    font-weight: 650;
    line-height: 24rpx;
  }

  &__illustration {
    position: absolute;
    top: 50%;
    right: 8rpx;
    width: 200rpx;
    height: 200rpx;
    transform: translateY(-50%);
  }
}
</style>
