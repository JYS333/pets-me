<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :closeable="false"
    :close-on-mask="true"
    :safe-area="true"
    aria-label="登录 Pets Me"
    @update:model-value="handleVisibilityChange"
  >
    <view class="login-sheet">
      <view class="login-sheet__mark" aria-hidden="true">P</view>
      <text class="login-sheet__title">登录 Pets Me</text>
      <text class="login-sheet__description">
        登录后可以发布内容、参与投票，并记录宠物成长。
      </text>

      <view class="login-sheet__actions">
        <pm-button
          block
          :loading="loading"
          :disabled="loading"
          @click="requestLogin"
        >
          微信登录
        </pm-button>
        <pm-button
          variant="ghost"
          block
          :disabled="loading"
          @click="close"
        >
          暂不登录
        </pm-button>
      </view>

      <text v-if="error" class="login-sheet__error">{{ error }}</text>
      <text class="login-sheet__agreement">
        登录即表示同意用户协议和隐私政策
      </text>
    </view>
  </pm-popup>
</template>

<script setup>
const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  error: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'login'])

function handleVisibilityChange(visible) {
  if (!visible && props.loading) return
  emit('update:modelValue', visible)
}

function requestLogin() {
  if (props.loading) return
  emit('login')
}

function close() {
  if (props.loading) return
  emit('update:modelValue', false)
}
</script>

<style lang="scss" scoped>
.login-sheet {
  display: flex;
  align-items: center;
  flex-direction: column;
  padding: var(--pm-space-3) 0 var(--pm-space-2);
  text-align: center;

  &__mark {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 104rpx;
    height: 88rpx;
    color: var(--pm-color-primary-strong);
    font-size: 42rpx;
    font-weight: 750;
    background: var(--pm-color-primary-soft);
    border-radius: 30rpx 30rpx 30rpx 10rpx;
    transform: rotate(-4deg);
  }

  &__title {
    margin-top: var(--pm-space-5);
    color: var(--pm-color-text);
    font-size: 38rpx;
    font-weight: 700;
    line-height: var(--pm-line-height-tight);
  }

  &__description {
    max-width: 560rpx;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-secondary);
    font-size: 25rpx;
    line-height: var(--pm-line-height-body);
  }

  &__actions {
    display: flex;
    width: 100%;
    flex-direction: column;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-6);
  }

  &__agreement {
    margin-top: var(--pm-space-4);
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
    line-height: 1.5;
  }

  &__error {
    margin-top: var(--pm-space-3);
    color: var(--pm-color-danger);
    font-size: 22rpx;
    line-height: 1.5;
  }
}
</style>
