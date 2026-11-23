<template>
  <settings-row
    icon="flower"
    title="主题配色"
    description="选择界面使用的主色与辅助色"
    label="主题配色"
    @select="emit('select')"
  >
    <template #suffix>
      <theme-swatch :colors="activePreset.swatches" :size="44" />
    </template>
  </settings-row>
</template>

<script setup>
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store'
import SettingsRow from './SettingsRow.vue'
import ThemeSwatch from './ThemeSwatch.vue'

const themeStore = useThemeStore()
const { activePreset } = storeToRefs(themeStore)
const emit = defineEmits(['select'])
</script>
