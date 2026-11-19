<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :safe-area="true"
    aria-label="验证手机号"
    @update:model-value="handleVisibilityChange"
  >
    <view class="phone-sheet">
      <view class="phone-sheet__header">
        <text class="phone-sheet__title pm-font-lingxin">验证手机号</text>
        <pm-brand />
      </view>
      <text class="phone-sheet__description">
        请输入白名单手机号完成身份验证。
      </text>

      <view class="phone-sheet__form">
        <pm-input
          :model-value="phone"
          label="手机号"
          placeholder="请输入大陆手机号"
          hint="仅支持 11 位中国大陆手机号"
          type="number"
          :maxlength="11"
          :clearable="!loading"
          :disabled="loading"
          :error="displayError"
          aria-label="手机号"
          @blur="handlePhoneBlur"
          @confirm="submitManualPhone"
          @clear="handlePhoneInput('')"
          @update:model-value="handlePhoneInput"
        />
        <pm-button
          block
          :loading="loading"
          :disabled="loading"
          @click="submitManualPhone"
        >
          验证白名单手机号
        </pm-button>
      </view>

      <!--
      微信手机号快速认证当前暂停使用，后续恢复时解注该入口。
      <view class="phone-sheet__divider" aria-hidden="true">
        <view class="phone-sheet__divider-line" />
        <text>或者</text>
        <view class="phone-sheet__divider-line" />
      </view>

      <pm-button
        variant="secondary"
        block
        open-type="getPhoneNumber"
        :loading="loading"
        :disabled="loading"
        @getphonenumber="handleQuickPhoneAuth"
      >
        使用微信手机号快速认证
      </pm-button>
      -->
    </view>
    <template #footer>
      <pm-button
        variant="ghost"
        block
        :disabled="loading"
        @click="close"
      >
        取消
      </pm-button>
    </template>
  </pm-popup>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const MAINLAND_PHONE_PATTERN = /^1[3-9]\d{9}$/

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

const emit = defineEmits([
  'update:modelValue',
  'manual-submit',
  'clear-error',
  // 'quick-auth',
  // 'quick-auth-error',
])
const phone = ref('')
const validationError = ref('')
const displayError = computed(() => validationError.value || props.error)

watch(
  () => props.modelValue,
  visible => {
    if (visible) return
    phone.value = ''
    validationError.value = ''
  },
)

function normalizePhone() {
  return String(phone.value || '').replace(/\D/g, '').slice(0, 11)
}

function validatePhone() {
  const value = normalizePhone()
  if (!value) {
    validationError.value = '请输入手机号'
    return false
  }
  if (value.length < 11) {
    validationError.value = '请输入完整的 11 位手机号'
    return false
  }
  if (!MAINLAND_PHONE_PATTERN.test(value)) {
    validationError.value = '请输入正确的大陆手机号'
    return false
  }

  validationError.value = ''
  return true
}

function handlePhoneInput(value) {
  phone.value = String(value || '').replace(/\D/g, '').slice(0, 11)
  validationError.value = ''
  emit('clear-error')
}

function handlePhoneBlur() {
  if (phone.value) validatePhone()
}

function submitManualPhone() {
  if (props.loading || !validatePhone()) return
  emit('manual-submit', normalizePhone())
}

// 微信手机号快速认证当前停用，后续恢复时解注该处理逻辑。
// function handleQuickPhoneAuth(event) {
//   if (props.loading) return

//   validationError.value = ''
//   emit('clear-error')

//   const { code, errMsg = '' } = event.detail || {}
//   if (code) {
//     emit('quick-auth', code)
//     return
//   }

//   emit(
//     'quick-auth-error',
//     errMsg.includes('deny') ? '已取消手机号认证' : '手机号认证失败，请重试',
//   )
// }

function handleVisibilityChange(visible) {
  if (!visible && props.loading) return
  if (visible) {
    phone.value = ''
    validationError.value = ''
  }
  emit('update:modelValue', visible)
}

function close() {
  if (props.loading) return
  emit('update:modelValue', false)
}
</script>

<style lang="scss" scoped>
.phone-sheet {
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
  }

  &__form {
    display: flex;
    width: 100%;
    flex-direction: column;
    gap: var(--pm-space-4);
    margin-top: var(--pm-space-5);
  }

  &__divider {
    display: flex;
    width: 100%;
    align-items: center;
    gap: var(--pm-space-3);
    margin: var(--pm-space-5) 0;
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__divider-line {
    height: 1px;
    flex: 1;
    background: var(--pm-color-surface-muted);
  }
}
</style>
