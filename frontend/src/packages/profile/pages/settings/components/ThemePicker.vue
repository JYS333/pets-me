<template>
  <pm-popup
    :model-value="modelValue"
    title="主题配色"
    max-height="86vh"
    @update:model-value="handleVisibilityChange"
  >
    <view
      class="theme-picker"
      aria-role="radiogroup"
      aria-label="主题配色"
    >
      <text class="theme-picker__hint">
        选择一组颜色，预览后应用。
      </text>
      <view class="theme-picker__grid">
        <view
          v-for="(preset, index) in themePresets"
          :key="preset.key"
          class="theme-picker__option"
          :class="{
            'theme-picker__option--selected': preset.key === draftThemeKey,
          }"
          aria-role="radio"
          :aria-checked="preset.key === draftThemeKey"
          :aria-label="getOptionLabel(preset, index)"
          hover-class="theme-picker__option--pressed"
          @tap="draftThemeKey = preset.key"
        >
          <view class="theme-picker__swatch-shell">
            <theme-swatch :colors="preset.swatches" :size="78" />
            <view
              v-if="preset.key === draftThemeKey"
              class="theme-picker__selected-mark"
            >
              <pm-icon
                name="checked-fill"
                :size="22"
                color="var(--pm-color-on-primary)"
              />
            </view>
          </view>
        </view>
      </view>
    </view>

    <template #footer>
      <view class="theme-preview">
        <view class="theme-preview__summary">
          <theme-swatch :colors="draftPreset.swatches" :size="104" />
          <view class="theme-preview__copy">
            <text class="theme-preview__caption">当前预览</text>
            <text class="theme-preview__value" aria-live="polite">
              {{ draftHexPair }}
            </text>
          </view>
        </view>

        <text v-if="errorMessage" class="theme-preview__error">
          {{ errorMessage }}
        </text>

        <pm-button
          class="theme-preview__action"
          :label="actionLabel"
          icon="checked"
          block
          :loading="isSaving"
          :disabled="isCurrentTheme"
          @click="applyTheme"
        />
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { AVAILABLE_THEME_PRESETS } from '@/constants/themePresets'
import { useThemeStore, useUserStore } from '@/store'
import ThemeSwatch from './ThemeSwatch.vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:modelValue'])
const themeStore = useThemeStore()
const userStore = useUserStore()
const { themeKey } = storeToRefs(themeStore)
const { isLoggedIn } = storeToRefs(userStore)
const themePresets = AVAILABLE_THEME_PRESETS
const draftThemeKey = ref(getSelectableThemeKey(themeKey.value))
const isSaving = ref(false)
const errorMessage = ref('')

const draftPreset = computed(() =>
  themePresets.find(preset => preset.key === draftThemeKey.value)
  || themePresets[0],
)
const draftHexPair = computed(() => draftPreset.value.swatches.join('/'))
const isCurrentTheme = computed(
  () => draftThemeKey.value === themeKey.value,
)
const actionLabel = computed(
  () => (isCurrentTheme.value ? '当前配色' : '使用此配色'),
)

watch(
  () => props.modelValue,
  visible => {
    if (!visible) return
    draftThemeKey.value = getSelectableThemeKey(themeKey.value)
    errorMessage.value = ''
  },
)

function getSelectableThemeKey(activeThemeKey) {
  return themePresets.some(preset => preset.key === activeThemeKey)
    ? activeThemeKey
    : themePresets[0].key
}

function getOptionLabel(preset, index) {
  return `主题 ${index + 1}：${preset.swatches.join('/')}`
}

function handleVisibilityChange(visible) {
  emit('update:modelValue', visible)
}

async function applyTheme() {
  if (isSaving.value || isCurrentTheme.value) return

  isSaving.value = true
  errorMessage.value = ''

  try {
    await themeStore.commitTheme(draftThemeKey.value, {
      syncRemote: isLoggedIn.value,
    })
    emit('update:modelValue', false)
    uni.$showToast('主题配色已更新')
  } catch (error) {
    errorMessage.value =
      error?.message || '保存失败，请检查网络后重试。'
    uni.$showToast(errorMessage.value)
  } finally {
    isSaving.value = false
  }
}
</script>

<style lang="scss" scoped>
.theme-picker {
  &__hint {
    display: block;
    margin-bottom: var(--pm-space-5);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    line-height: 1.6;
  }

  &__grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: var(--pm-space-4) var(--pm-space-3);
  }

  &__option {
    display: flex;
    min-height: 112rpx;
    align-items: center;
    justify-content: center;
    border-radius: var(--pm-radius-md);
    transition:
      opacity var(--pm-duration-fast) ease,
      transform var(--pm-duration-fast) ease;

    &--pressed {
      opacity: 0.68;
    }
  }

  &__swatch-shell {
    position: relative;
    display: flex;
    padding: 8rpx;
    border-radius: 50%;
    box-shadow: 0 0 0 2rpx var(--pm-color-surface-muted);
    transition: box-shadow var(--pm-duration-fast) ease;
  }

  &__option--selected &__swatch-shell {
    box-shadow: 0 0 0 4rpx var(--pm-color-primary);
  }

  &__selected-mark {
    position: absolute;
    right: 0;
    bottom: 2rpx;
    display: flex;
    width: 34rpx;
    height: 34rpx;
    align-items: center;
    justify-content: center;
    color: var(--pm-color-on-primary);
    background: var(--pm-color-primary);
    border-radius: 50%;
    box-shadow: 0 4rpx 12rpx rgba(48, 46, 40, 0.16);
  }
}

.theme-preview {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);

  &__summary {
    display: flex;
    align-items: center;
    gap: var(--pm-space-4);
    padding: var(--pm-space-4);
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 6rpx;
  }

  &__caption {
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__value {
    color: var(--pm-color-text);
    font-family: 'Century Gothic', 'PingFang SC', sans-serif;
    font-size: var(--pm-font-size-control);
    font-weight: 650;
    letter-spacing: 0.5rpx;
    line-height: 1.4;
    overflow-wrap: anywhere;
  }

  &__error {
    color: var(--pm-color-danger);
    font-size: var(--pm-font-size-caption);
    line-height: 1.55;
  }

  &__action {
    margin-top: var(--pm-space-1);
  }
}

@media (prefers-reduced-motion: reduce) {
  .theme-picker__option,
  .theme-picker__swatch-shell {
    transition: none;
  }
}
</style>
