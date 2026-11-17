<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :safe-area="true"
    aria-label="登录 Pets Me"
    @update:model-value="handleVisibilityChange"
  >
    <view class="login-sheet">
      <view class="login-sheet__header">
        <text class="login-sheet__title pm-font-lingxin">登录</text>
        <pm-brand />
      </view>
      <text class="login-sheet__description">
        登录后可以发布内容、参与投票，并记录宠物成长。
      </text>

      <text v-if="error" class="login-sheet__error">{{ error }}</text>
      <view
        class="login-sheet__agreement"
        aria-role="checkbox"
        :aria-label="'请先阅读并同意《PetsMe用户隐私协议》'"
        :aria-checked="hasAgreedToPrivacy"
        hover-class="login-sheet__agreement--pressed"
        @tap="togglePrivacyAgreement"
      >
        <pm-icon
          :name="hasAgreedToPrivacy ? 'checked-fill' : 'unchecked'"
          :size="32"
          :color="
            hasAgreedToPrivacy
              ? 'var(--pm-color-primary)'
              : 'var(--pm-color-text-muted)'
          "
        />
        <text class="login-sheet__agreement-text">
          请先阅读并同意《PetsMe用户隐私协议》
        </text>
      </view>
    </view>
    <template #footer>
      <view class="login-sheet__footer">
        <view class="login-sheet__action">
          <pm-button
            variant="ghost"
            block
            :disabled="loading"
            @click="close"
          >
            暂不登录
          </pm-button>
        </view>
        <view class="login-sheet__action">
          <pm-button
            block
            :loading="loading"
            :disabled="loading || !hasAgreedToPrivacy"
            @click="requestLogin"
          >
            微信登录
          </pm-button>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { ref, watch } from 'vue'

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
const hasAgreedToPrivacy = ref(false)

watch(
  () => props.modelValue,
  visible => {
    if (!visible) hasAgreedToPrivacy.value = false
  },
)

function handleVisibilityChange(visible) {
  if (!visible && props.loading) return
  emit('update:modelValue', visible)
}

function requestLogin() {
  if (props.loading || !hasAgreedToPrivacy.value) return
  emit('login')
}

function close() {
  if (props.loading) return
  emit('update:modelValue', false)
}

function togglePrivacyAgreement() {
  if (props.loading) return
  hasAgreedToPrivacy.value = !hasAgreedToPrivacy.value
}
</script>

<style lang="scss" scoped>
.login-sheet {
  display: flex;
  align-items: center;
  flex-direction: column;
  padding-top: var(--pm-space-2);
  text-align: center;

  &__header {
    display: flex;
    width: 100%;
    align-items: center;
    justify-content: center;
    gap: var(--pm-space-3);
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 700;
    line-height: 40rpx;
    text-align: left;
  }

  &__description {
    width: 100%;
    margin-top: var(--pm-space-5);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body-small);
    line-height: 1.5;
    white-space: nowrap;
  }

  &__footer {
    display: grid;
    width: 100%;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--pm-space-3);
  }

  &__action {
    min-width: 0;
  }

  &__agreement {
    display: flex;
    width: 100%;
    min-height: 88rpx;
    align-items: center;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-3);
    padding: 0 var(--pm-space-1);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.5;
    text-align: left;
    transition: opacity var(--pm-duration-fast) ease;

    &--pressed {
      opacity: 0.7;
    }
  }

  &__agreement-text {
    flex: 1;
  }

  &__error {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-danger);
    font-size: 22rpx;
    line-height: 1.5;
  }
}
</style>
