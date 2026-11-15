<template>
  <view class="profile-gender-field">
    <view class="profile-gender-field__label-row">
      <text class="profile-gender-field__label">性别</text>
      <text class="profile-gender-field__hint">公开时显示在用户名右侧</text>
    </view>

    <view class="profile-gender-field__options" aria-role="radiogroup">
      <view
        v-for="option in GENDER_OPTIONS"
        :key="option.value"
        class="profile-gender-option"
        :class="{
          'profile-gender-option--selected': modelValue === option.value,
        }"
        aria-role="radio"
        :aria-label="option.label"
        :aria-checked="modelValue === option.value"
        hover-class="profile-gender-option--pressed"
        @tap="selectGender(option.value)"
      >
        <pm-icon
          v-if="option.icon"
          :name="option.icon"
          :size="30"
          :color="option.color"
        />
        <text class="profile-gender-option__label">{{ option.label }}</text>
        <pm-icon
          v-if="modelValue === option.value"
          class="profile-gender-option__check"
          name="checked-fill"
          :size="22"
          :color="option.color"
        />
      </view>
    </view>
  </view>
</template>

<script setup>
defineProps({
  modelValue: {
    type: Number,
    default: 0,
  },
})

const emit = defineEmits(['update:modelValue'])

const GENDER_OPTIONS = [
  {
    value: 1,
    label: '男生',
    icon: 'human-male',
    color: 'var(--pm-color-male)',
  },
  {
    value: 2,
    label: '女生',
    icon: 'human-female',
    color: 'var(--pm-color-primary)',
  },
  {
    value: 0,
    label: '不愿透露',
    icon: '',
    color: 'var(--pm-color-text-muted)',
  },
]

function selectGender(value) {
  emit('update:modelValue', value)
}
</script>

<style lang="scss" scoped>
.profile-gender-field {
  &__label-row {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--pm-space-3);
    margin-bottom: var(--pm-space-3);
    padding-left: 4rpx;
  }

  &__label {
    color: var(--pm-color-text);
    font-size: 24rpx;
    font-weight: 650;
  }

  &__hint {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    text-align: right;
  }

  &__options {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: var(--pm-space-2);
  }
}

.profile-gender-option {
  display: flex;
  min-width: 0;
  min-height: 96rpx;
  align-items: center;
  justify-content: center;
  gap: var(--pm-space-1);
  padding: 0 var(--pm-space-2);
  color: var(--pm-color-text-secondary);
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-md);
  transition:
    background-color var(--pm-duration-fast) ease,
    box-shadow var(--pm-duration-fast) ease;

  &--selected {
    color: var(--pm-color-text);
    background: var(--pm-color-surface);
    box-shadow: 0 8rpx 28rpx rgba(48, 46, 40, 0.08);
  }

  &--pressed {
    opacity: 0.7;
  }

  &__label {
    overflow: hidden;
    font-size: 24rpx;
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__check {
    flex: 0 0 auto;
  }
}
</style>
