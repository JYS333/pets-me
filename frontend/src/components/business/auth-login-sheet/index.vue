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

      <view class="login-sheet__agreement">
        <view
          class="login-sheet__agreement-toggle"
          aria-role="checkbox"
          :aria-label="'请先阅读并同意《PetsMe用户隐私协议》'"
          :aria-checked="hasAgreedToPrivacy"
          hover-class="login-sheet__agreement-toggle--pressed"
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
          <text>请先阅读并同意</text>
        </view>
        <view
          class="login-sheet__agreement-link-wrap"
          aria-role="link"
          aria-label="查看《PetsMe用户隐私协议》"
          @tap.stop="openPrivacyPolicy"
        >
          <text
            class="login-sheet__agreement-link"
          >
            《PetsMe用户隐私协议》
          </text>
        </view>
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
            手机号登录
          </pm-button>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { ref, watch } from 'vue'
import {
  POLICY_TYPES,
  createPolicyUrl,
} from '@/constants/policies'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  loading: {
    type: Boolean,
    default: false,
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

function openPrivacyPolicy() {
  if (props.loading) return
  uni.$router.navigateTo({
    url: createPolicyUrl(POLICY_TYPES.PRIVACY),
  })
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
    justify-content: center;
    gap: 4rpx;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.5;
    text-align: left;
  }

  &__agreement-toggle {
    display: flex;
    min-height: 88rpx;
    align-items: center;
    gap: var(--pm-space-2);
    white-space: nowrap;
    transition: opacity var(--pm-duration-fast) ease;

    &--pressed {
      opacity: 0.7;
    }
  }

  &__agreement-link-wrap {
    display: flex;
    min-height: 88rpx;
    align-items: center;
    white-space: nowrap;
  }

  &__agreement-link {
    color: var(--pm-color-primary-strong);
    text-decoration: underline;
  }

}
</style>
