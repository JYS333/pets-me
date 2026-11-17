<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :safe-area="true"
    aria-label="登录 Pets Me"
    @update:model-value="handleVisibilityChange"
  >
    <view class="login-sheet">
      <pm-brand class="login-sheet__brand" />
      <text class="login-sheet__title pm-font-lingxin">登录 Pets Me</text>
      <text class="login-sheet__description">
        登录后可以发布内容、参与投票，并记录宠物成长。
      </text>

      <text v-if="error" class="login-sheet__error">{{ error }}</text>
      <text class="login-sheet__agreement">
        登录即表示同意用户协议和隐私政策
      </text>
    </view>
    <template #footer>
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
    </template>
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

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 700;
    line-height: 40rpx;
  }

  &__brand {
    margin-bottom: var(--pm-space-4);
  }

  &__description {
    max-width: 560rpx;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body);
    line-height: var(--pm-line-height-body);
  }

  &__actions {
    display: flex;
    width: 100%;
    flex-direction: column;
    gap: var(--pm-space-3);
  }

  &__agreement {
    margin-top: var(--pm-space-4);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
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
