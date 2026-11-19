<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    :safe-area="true"
    aria-label="手机号注册"
    @update:model-value="handleVisibilityChange"
  >
    <view class="phone-sheet">
      <view class="phone-sheet__header">
        <text class="phone-sheet__title pm-font-lingxin">手机号注册</text>
        <pm-brand />
      </view>
      <text class="phone-sheet__description">
        请使用中国大陆格式的11位手机号注册
      </text>

      <view class="phone-sheet__form">
        <pm-input
          :model-value="phone"
          label="手机号"
          placeholder="请输入手机号"
          type="number"
          :maxlength="11"
          :clearable="!loading"
          :disabled="loading"
          aria-label="手机号"
          @blur="handlePhoneBlur"
          @clear="handlePhoneInput('')"
          @update:model-value="handlePhoneInput"
        />

        <pm-input
          :model-value="nickname"
          label="昵称"
          placeholder="请输入昵称"
          :maxlength="20"
          :clearable="!loading"
          :disabled="loading"
          :hint="`${nickname.length}/20`"
          aria-label="昵称"
          @clear="nickname = ''"
          @update:model-value="nickname = $event"
        />

        <view class="phone-sheet__field">
          <text class="phone-sheet__label">性别（选填）</text>
          <view
            class="phone-sheet__gender-options"
            aria-role="radiogroup"
            aria-label="性别"
          >
            <view
              v-for="option in genderOptions"
              :key="option.value"
              class="phone-sheet__gender-option"
              :class="{
                'phone-sheet__gender-option--selected':
                  gender === option.value,
                'phone-sheet__gender-option--disabled': loading,
              }"
              aria-role="radio"
              :aria-label="option.label"
              :aria-checked="gender === option.value"
              :aria-disabled="loading"
              @tap="selectGender(option.value)"
            >
              <text>{{ option.label }}</text>
              <pm-icon
                v-if="gender === option.value"
                name="checked-fill"
                :size="26"
                color="var(--pm-color-secondary-strong)"
              />
            </view>
          </view>
        </view>

        <pm-input
          :model-value="city"
          label="城市（选填）"
          placeholder="请输入城市"
          :maxlength="32"
          :clearable="!loading"
          :disabled="loading"
          :hint="`${city.length}/32`"
          aria-label="城市"
          @clear="city = ''"
          @update:model-value="city = $event"
        />
      </view>
    </view>
    <template #footer>
      <view class="phone-sheet__footer">
        <view class="phone-sheet__action">
          <pm-button
            variant="ghost"
            block
            :disabled="loading"
            @click="close"
          >
            取消
          </pm-button>
        </view>
        <view class="phone-sheet__action">
          <pm-button
            block
            :loading="loading"
            :disabled="loading"
            @click="submitRegistration"
          >
            确认注册
          </pm-button>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { ref, watch } from 'vue'

const MAINLAND_PHONE_PATTERN = /^1[3-9]\d{9}$/
const genderOptions = [
  { label: '不公开', value: 0 },
  { label: '男生', value: 1 },
  { label: '女生', value: 2 },
]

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

const emit = defineEmits([
  'update:modelValue',
  'register-submit',
])
const phone = ref('')
const nickname = ref('')
const gender = ref(0)
const city = ref('')

watch(
  () => props.modelValue,
  visible => {
    if (!visible) resetForm()
  },
)

function resetForm() {
  phone.value = ''
  nickname.value = ''
  gender.value = 0
  city.value = ''
}

function normalizePhone() {
  return String(phone.value || '').replace(/\D/g, '').slice(0, 11)
}

function validatePhone() {
  const value = normalizePhone()
  if (!value) {
    uni.$showToast('请输入手机号')
    return false
  }
  if (value.length < 11) {
    uni.$showToast('请输入完整的 11 位手机号')
    return false
  }
  if (!MAINLAND_PHONE_PATTERN.test(value)) {
    uni.$showToast('请输入正确的大陆手机号')
    return false
  }
  return true
}

function handlePhoneInput(value) {
  phone.value = String(value || '').replace(/\D/g, '').slice(0, 11)
}

function handlePhoneBlur() {
  if (phone.value) validatePhone()
}

function selectGender(value) {
  if (props.loading) return
  gender.value = value
}

function submitRegistration() {
  if (props.loading || !validatePhone()) return

  const normalizedNickname = nickname.value.trim()
  if (!normalizedNickname) {
    uni.$showToast('请输入昵称')
    return
  }

  const normalizedCity = city.value.trim()
  emit('register-submit', {
    phone: normalizePhone(),
    nickname: normalizedNickname,
    gender: gender.value,
    city: normalizedCity,
  })
}

function handleVisibilityChange(visible) {
  if (!visible && props.loading) return
  if (visible) resetForm()
  emit('update:modelValue', visible)
}

function close() {
  if (props.loading) return
  emit('update:modelValue', false)
}
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
