<!-- 发帖与投票共用的关联宠物入口。 -->
<template>
  <view
    class="compose-pet-link"
    aria-role="button"
    :aria-label="pet ? `已关联${pet.name}，点击更换` : '选择关联宠物'"
    @tap="emit('select')"
  >
    <pm-avatar
      v-if="pet"
      :src="pet.avatarUrl"
      :name="pet.name"
      :size="72"
    />
    <view v-else class="compose-pet-link__placeholder" aria-hidden="true">
      <pm-icon name="paw" :size="34" />
    </view>

    <view class="compose-pet-link__copy">
      <text class="compose-pet-link__title">
        {{ pet?.name || '选择一只宠物' }}
      </text>
      <text class="compose-pet-link__description">
        {{ pet ? `${pet.category?.name || '分类待补充'} · 点击更换` : emptyDescription }}
      </text>
    </view>

    <pm-icon
      name="arrow-left"
      :size="26"
      :rotate="180"
      color="var(--pm-color-text-muted)"
    />
  </view>
</template>

<script setup>
defineProps({
  pet: {
    type: Object,
    default: null,
  },
  emptyDescription: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['select'])
</script>

<style lang="scss" scoped>
.compose-pet-link {
  display: flex;
  min-height: 120rpx;
  align-items: center;
  gap: var(--pm-space-3);
  padding: var(--pm-space-4);
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-md);
  transition:
    background-color var(--pm-duration-fast) ease,
    opacity var(--pm-duration-fast) ease;

  &__placeholder {
    display: flex;
    width: 72rpx;
    height: 72rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-secondary);
    background: var(--pm-color-secondary-soft);
    border-radius: 50%;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4rpx;
  }

  &__title {
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__description {
    overflow: hidden;
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
