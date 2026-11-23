import assert from 'node:assert/strict'
import {
  AVAILABLE_THEME_PRESETS,
  DEFAULT_THEME_KEY,
  THEME_PRESETS,
  getContrastRatio,
  getThemePreset,
  isAvailableThemePresetKey,
} from '../src/constants/themePresets.js'

assert.equal(THEME_PRESETS.length, 10)
assert.equal(AVAILABLE_THEME_PRESETS.length, 4)
assert.deepEqual(
  AVAILABLE_THEME_PRESETS.map(preset => preset.key),
  ['theme-01', 'theme-02', 'theme-03', 'theme-09'],
)
assert.equal(isAvailableThemePresetKey('theme-02'), true)
assert.equal(isAvailableThemePresetKey('theme-04'), false)
assert.equal(getThemePreset(DEFAULT_THEME_KEY).key, DEFAULT_THEME_KEY)
assert.equal(getThemePreset('missing-theme').key, DEFAULT_THEME_KEY)
assert.deepEqual(
  getThemePreset(DEFAULT_THEME_KEY).swatches,
  ['#bd4d37', '#52664e'],
)

for (const preset of THEME_PRESETS) {
  assert.match(preset.key, /^theme-\d{2}$/)
  assert.equal(preset.swatches.length, 2)
  assert.ok(
    preset.swatches.every(color => /^#[0-9a-f]{6}$/.test(color)),
    `${preset.key} 原始色值格式无效`,
  )
  assert.ok(
    getContrastRatio(preset.tokens.primary, preset.tokens.onPrimary) >= 4.5,
    `${preset.key} 主色前景对比度不足`,
  )
  if (preset.tokens.isDark) {
    assert.equal(
      preset.tokens.onPrimary,
      '#ffffff',
      `${preset.key} 暗色实底必须使用亮白前景`,
    )
  }
  assert.ok(
    getContrastRatio(
      preset.tokens.primary,
      preset.tokens.background,
    ) >= (preset.tokens.isDark ? 3 : 4.5),
    `${preset.key} 主色与页面背景对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.highlightStrong,
      preset.tokens.highlightSoft,
    ) >= 4.5,
    `${preset.key} 高亮文字与浅底对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.highlightSolid,
      preset.tokens.onHighlightSolid,
    ) >= 4.5,
    `${preset.key} 高亮实底前景对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.supportStrong,
      preset.tokens.supportSoft,
    ) >= 4.5,
    `${preset.key} 衬托文字与浅底对比度不足`,
  )
  for (const surfaceKey of [
    'background',
    'surface',
    'surfaceRaised',
    'surfaceMuted',
  ]) {
    assert.ok(
      getContrastRatio(preset.tokens.text, preset.tokens[surfaceKey])
        >= 4.5,
      `${preset.key} 正文与 ${surfaceKey} 对比度不足`,
    )
    assert.ok(
      getContrastRatio(
        preset.tokens.textSecondary,
        preset.tokens[surfaceKey],
      ) >= 4.5,
      `${preset.key} 次文与 ${surfaceKey} 对比度不足`,
    )
    assert.ok(
      getContrastRatio(
        preset.tokens.textMuted,
        preset.tokens[surfaceKey],
      ) >= 4.5,
      `${preset.key} 弱文与 ${surfaceKey} 对比度不足`,
    )
  }
  assert.ok(
    getContrastRatio(
      preset.tokens.primaryStrong,
      preset.tokens.primarySoft,
    ) >= 4.5,
    `${preset.key} 主色文字与浅底对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.secondarySolid,
      preset.tokens.onSecondarySolid,
    ) >= 4.5,
    `${preset.key} 辅助实底前景对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.secondaryStrong,
      preset.tokens.secondarySoft,
    ) >= 4.5,
    `${preset.key} 辅助色文字与浅底对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.secondaryStrong,
      preset.tokens.onSecondaryStrong,
    ) >= 4.5,
    `${preset.key} 辅助加强色前景对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.onSecondary,
      preset.tokens.secondary,
    ) >= 4.5,
    `${preset.key} 辅助色前景对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.success,
      preset.tokens.successSoft,
    ) >= 4.5,
    `${preset.key} 成功色对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.danger,
      preset.tokens.dangerSoft,
    ) >= 4.5,
    `${preset.key} 错误色对比度不足`,
  )
  assert.ok(
    getContrastRatio(
      preset.tokens.warning,
      preset.tokens.warningSoft,
    ) >= 4.5,
    `${preset.key} 警告色对比度不足`,
  )
}

console.log('4 active themes, 10 registered presets and contrast constraints OK')
