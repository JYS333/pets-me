import {
  BLACK,
  DEFAULT_NEUTRAL_TOKENS,
  PAGE_BACKGROUND,
  PAGE_TEXT,
  THEME_DEFINITIONS,
  WHITE,
} from './themeDefinitions.js'

export const DEFAULT_THEME_KEY = 'theme-01'

function hexToRgb(hex) {
  return hex
    .slice(1)
    .match(/.{2}/g)
    .map(channel => Number.parseInt(channel, 16))
}

function rgbToHex(rgb) {
  return `#${rgb
    .map(channel => Math.round(Math.max(0, Math.min(255, channel))))
    .map(channel => channel.toString(16).padStart(2, '0'))
    .join('')}`
}

function mixColors(color, baseColor, weight) {
  const foreground = hexToRgb(color)
  const background = hexToRgb(baseColor)

  return rgbToHex(
    foreground.map(
      (channel, index) =>
        channel * weight + background[index] * (1 - weight),
    ),
  )
}

function getLuminance(hex) {
  return hexToRgb(hex)
    .map(channel => channel / 255)
    .map(channel =>
      channel <= 0.04045
        ? channel / 12.92
        : ((channel + 0.055) / 1.055) ** 2.4,
    )
    .reduce(
      (total, channel, index) =>
        total + channel * [0.2126, 0.7152, 0.0722][index],
      0,
    )
}

export function getContrastRatio(firstColor, secondColor) {
  const firstLuminance = getLuminance(firstColor)
  const secondLuminance = getLuminance(secondColor)
  const lighter = Math.max(firstLuminance, secondLuminance)
  const darker = Math.min(firstLuminance, secondLuminance)

  return (lighter + 0.05) / (darker + 0.05)
}

function darkenUntilContrast(color, background, minimumRatio) {
  let rgb = hexToRgb(color)
  let currentColor = color
  let attempts = 0

  while (
    getContrastRatio(currentColor, background) < minimumRatio
    && attempts < 100
  ) {
    rgb = rgb.map(channel => channel * 0.97)
    currentColor = rgbToHex(rgb)
    attempts += 1
  }

  return currentColor
}

function resolveOnColor(background) {
  const candidates = [PAGE_TEXT, BLACK, WHITE]
  return (
    candidates.find(
      color => getContrastRatio(color, background) >= 4.5,
    ) || WHITE
  )
}

function toRgba(hex, alpha) {
  const [red, green, blue] = hexToRgb(hex)
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`
}

/**
 * 将设计提供的两色组合展开为完整且可访问的主题令牌。
 * 原始色值保留给选择器预览，交互色按对比度约束生成。
 * @param {Object} definition 主题原始配色
 * @returns {Object} 主题预设
 */
function createThemePreset(definition) {
  const primary = darkenUntilContrast(
    darkenUntilContrast(definition.primary, WHITE, 4.5),
    PAGE_BACKGROUND,
    4.5,
  )
  const primarySoft = mixColors(primary, PAGE_BACKGROUND, 0.1)
  const primarySelected = mixColors(primary, PAGE_BACKGROUND, 0.18)
  const primaryStrong = darkenUntilContrast(primary, primarySoft, 4.5)
  const support = definition.support || definition.primary
  const supportSoft = mixColors(support, PAGE_BACKGROUND, 0.14)
  const supportSelected = mixColors(support, PAGE_BACKGROUND, 0.26)
  const supportStrong = darkenUntilContrast(support, supportSoft, 4.5)
  const highlight = definition.highlight || definition.secondary
  const highlightSoft = mixColors(highlight, PAGE_BACKGROUND, 0.14)
  const highlightSelected = mixColors(highlight, PAGE_BACKGROUND, 0.26)
  const highlightStrong = darkenUntilContrast(
    darkenUntilContrast(highlight, highlightSoft, 4.5),
    PAGE_BACKGROUND,
    4.5,
  )
  const highlightSolid = darkenUntilContrast(highlight, WHITE, 4.5)

  const generatedTokens = {
    ...DEFAULT_NEUTRAL_TOKENS,
    primary,
    primaryStrong,
    primarySoft,
    primarySelected,
    onPrimary: WHITE,
    support,
    supportStrong,
    supportSoft,
    supportSelected,
    onSupport: resolveOnColor(support),
    highlight,
    highlightStrong,
    highlightSoft,
    highlightSelected,
    highlightSolid,
    onHighlight: resolveOnColor(highlight),
    onHighlightSolid: WHITE,
    secondary: highlight,
    secondaryStrong: highlightStrong,
    secondarySoft: highlightSoft,
    secondarySelected: highlightSelected,
    onSecondary: resolveOnColor(highlight),
    onSecondaryStrong: WHITE,
    secondarySolid: highlightSolid,
    onSecondarySolid: WHITE,
    primaryGlow: toRgba(primary, 0.16),
    secondaryGlow: toRgba(highlight, 0.14),
    focus: toRgba(highlightStrong, 0.24),
    primaryShadow: toRgba(primary, 0.18),
    secondaryShadow: toRgba(highlight, 0.18),
  }

  return Object.freeze({
    key: definition.key,
    enabled: definition.enabled !== false,
    swatches: Object.freeze([...definition.swatches]),
    tokens: Object.freeze({
      ...generatedTokens,
      ...(definition.tokens || {}),
    }),
  })
}

export const THEME_PRESETS = Object.freeze(
  THEME_DEFINITIONS.map(createThemePreset),
)

export const AVAILABLE_THEME_PRESETS = Object.freeze(
  THEME_PRESETS.filter(preset => preset.enabled),
)

const THEME_PRESET_MAP = new Map(
  THEME_PRESETS.map(preset => [preset.key, preset]),
)

const AVAILABLE_THEME_KEY_SET = new Set(
  AVAILABLE_THEME_PRESETS.map(preset => preset.key),
)

/**
 * @param {string} key 主题稳定键
 * @returns {boolean} 是否为已登记主题
 */
export function isThemePresetKey(key) {
  return THEME_PRESET_MAP.has(key)
}

/**
 * @param {string} key 主题稳定键
 * @returns {boolean} 是否为当前可选择的主题
 */
export function isAvailableThemePresetKey(key) {
  return AVAILABLE_THEME_KEY_SET.has(key)
}

/**
 * @param {string} key 主题稳定键
 * @returns {Object} 主题预设；未知键回退默认主题
 */
export function getThemePreset(key) {
  return THEME_PRESET_MAP.get(key) || THEME_PRESET_MAP.get(DEFAULT_THEME_KEY)
}

/**
 * @param {Object} preset 主题预设
 * @returns {Object} 可直接绑定到页面根节点的 CSS 变量
 */
export function getThemeCssVariables(preset) {
  const tokens = preset.tokens

  return {
    '--pm-color-background': tokens.background,
    '--pm-color-surface': tokens.surface,
    '--pm-color-surface-raised': tokens.surfaceRaised,
    '--pm-color-surface-muted': tokens.surfaceMuted,
    '--pm-color-skeleton-base': tokens.skeletonBase,
    '--pm-color-skeleton-highlight': tokens.skeletonHighlight,
    '--pm-color-border': tokens.border,
    '--pm-color-text': tokens.text,
    '--pm-color-text-secondary': tokens.textSecondary,
    '--pm-color-text-muted': tokens.textMuted,
    '--pm-color-danger': tokens.danger,
    '--pm-color-danger-soft': tokens.dangerSoft,
    '--pm-color-success': tokens.success,
    '--pm-color-success-soft': tokens.successSoft,
    '--pm-color-warning': tokens.warning,
    '--pm-color-warning-soft': tokens.warningSoft,
    '--pm-color-overlay-background': tokens.overlayBackground,
    '--pm-color-primary': tokens.primary,
    '--pm-color-primary-strong': tokens.primaryStrong,
    '--pm-color-primary-soft': tokens.primarySoft,
    '--pm-color-primary-selected': tokens.primarySelected,
    '--pm-color-on-primary': tokens.onPrimary,
    '--pm-color-support': tokens.support,
    '--pm-color-support-strong': tokens.supportStrong,
    '--pm-color-support-soft': tokens.supportSoft,
    '--pm-color-support-selected': tokens.supportSelected,
    '--pm-color-on-support': tokens.onSupport,
    '--pm-color-highlight': tokens.highlight,
    '--pm-color-highlight-strong': tokens.highlightStrong,
    '--pm-color-highlight-soft': tokens.highlightSoft,
    '--pm-color-highlight-selected': tokens.highlightSelected,
    '--pm-color-highlight-solid': tokens.highlightSolid,
    '--pm-color-on-highlight': tokens.onHighlight,
    '--pm-color-on-highlight-solid': tokens.onHighlightSolid,
    '--pm-color-secondary': tokens.secondary,
    '--pm-color-secondary-strong': tokens.secondaryStrong,
    '--pm-color-secondary-soft': tokens.secondarySoft,
    '--pm-color-secondary-selected': tokens.secondarySelected,
    '--pm-color-on-secondary': tokens.onSecondary,
    '--pm-color-on-secondary-strong': tokens.onSecondaryStrong,
    '--pm-color-secondary-solid': tokens.secondarySolid,
    '--pm-color-on-secondary-solid': tokens.onSecondarySolid,
    '--pm-color-primary-glow': tokens.primaryGlow,
    '--pm-color-secondary-glow': tokens.secondaryGlow,
    '--pm-color-focus': tokens.focus,
    '--pm-mask': tokens.mask,
    '--pm-shadow-card': tokens.shadowCard,
    '--pm-shadow-float': tokens.shadowFloat,
    '--pm-shadow-button': `0 8rpx 24rpx ${tokens.primaryShadow}`,
    '--pm-shadow-secondary-button': `0 8rpx 24rpx ${tokens.secondaryShadow}`,
  }
}
