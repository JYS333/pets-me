<template>
  <view
    class="linked-pet-card"
    :class="{ 'linked-pet-card--with-mbti': mbtiCode }"
    aria-role="button"
    :aria-label="accessibleLabel"
    @tap="emit('open', pet)"
  >
    <pm-image
      :src="pet.avatarUrl"
      width="96rpx"
      height="96rpx"
      :radius="20"
      :image-label="pet.name"
    />
    <view class="linked-pet-card__copy">
      <text class="linked-pet-card__context">这条日常里的小伙伴</text>
      <text class="linked-pet-card__name">{{ pet.name }}</text>
      <text class="linked-pet-card__meta">
        {{ pet.category?.name || '分类待补充' }}
      </text>
    </view>
    <view v-if="mbtiCode" class="linked-pet-card__mbti">
      <view
        v-if="mbtiImage"
        class="linked-pet-card__illustration"
      >
        <pm-image
          :src="mbtiImage"
          width="100%"
          height="100%"
          :radius="0"
          mode="aspectFit"
          image-label=""
          error-text="画像暂不可用"
          :show-skeleton="false"
          transparent
        />
      </view>
      <text class="linked-pet-card__mbti-code">{{ mbtiCode }}型</text>
    </view>
    <pm-icon
      v-else
      name="arrow-left"
      :size="24"
      :rotate="180"
      color="var(--pm-color-secondary-strong)"
    />
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { getMbtiPersonalityImage } from '@/constants/mbtiImages'

const props = defineProps({
  pet: {
    type: Object,
    required: true,
  },
})

const emit = defineEmits(['open'])
const mbtiCode = computed(() =>
  String(props.pet?.mbti?.typeCode || '').trim().toUpperCase(),
)
const mbtiImage = computed(() =>
  getMbtiPersonalityImage(mbtiCode.value),
)
const accessibleLabel = computed(() => {
  const typeLabel = mbtiCode.value ? `，${mbtiCode.value}型` : ''
  return `进入${props.pet.name}的个宠空间${typeLabel}`
})
</script>

<style lang="scss" scoped>
.linked-pet-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--pm-space-3);
  margin-top: var(--pm-space-5);
  padding: var(--pm-space-3);
  color: var(--pm-color-secondary-strong);
  background: var(--pm-color-secondary-soft);
  border-radius: var(--pm-radius-md);

  &:active {
    opacity: 0.74;
  }

  &--with-mbti {
    margin-top: var(--pm-space-8);

    .linked-pet-card__copy {
      padding-right: 192rpx;
    }
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
  }

  &__context,
  &__meta {
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__name {
    margin: 2rpx 0;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
  }

  &__mbti {
    position: absolute;
    top: -64rpx;
    right: var(--pm-space-4);
    display: flex;
    width: 192rpx;
    align-items: center;
    flex-direction: column;
    pointer-events: none;
  }

  &__illustration {
    width: 184rpx;
    height: 184rpx;
  }

  &__mbti-code {
    margin-top: -4rpx;
    color: var(--pm-color-secondary-strong);
    font-size: var(--pm-font-size-caption);
    font-weight: 700;
    line-height: 30rpx;
    white-space: nowrap;
  }
}
</style>
