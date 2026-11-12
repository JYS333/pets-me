<template>
  <app-shell>
    <view class="avatar-editor pm-page">
      <pm-navbar title="编辑形象" />

      <view v-if="isLoading" class="avatar-editor__loading pm-container">
        <pm-skeleton width="100%" height="620" :radius="32" />
        <pm-skeleton width="72%" height="44" :radius="12" />
      </view>

      <view v-else-if="errorMessage" class="avatar-editor__state pm-container">
        <pm-empty title="形象编辑器加载失败" :description="errorMessage">
          <pm-button @click="loadManifest">重新加载</pm-button>
        </pm-empty>
      </view>

      <scroll-view
        v-else
        class="avatar-editor__scroll"
        scroll-y
        :style="{ height: scrollHeight }"
      >
        <view class="avatar-editor__content pm-container">
          <view class="avatar-editor__steps">
            <view
              v-for="(step, index) in steps"
              :key="step"
              class="avatar-step"
              :class="{ 'avatar-step--active': currentStep === index }"
            >
              <text class="avatar-step__index">{{ index + 1 }}</text>
              <text class="avatar-step__label">{{ step }}</text>
            </view>
          </view>

          <view class="avatar-preview">
            <canvas
              id="avatar-editor-canvas"
              type="2d"
              class="avatar-preview__canvas"
            />
            <view class="avatar-preview__color">
              <view
                class="avatar-preview__swatch"
                :style="{ background: config.coatColor }"
              />
              <text>{{ selectedBase?.name }}</text>
            </view>
          </view>

          <view v-if="currentStep === 0" class="avatar-options">
            <text class="avatar-options__title">选择基底</text>
            <view class="avatar-bases">
              <view
                v-for="base in manifest.bases"
                :key="base.id"
                class="avatar-base"
                :class="{ 'avatar-base--active': config.baseId === base.id }"
                @tap="selectBase(base)"
              >
                <pm-image
                  :src="base.previewUrl"
                  width="100%"
                  height="220rpx"
                  :radius="20"
                  :image-label="base.name"
                />
                <text>{{ base.name }}</text>
              </view>
            </view>
          </view>

          <view v-else-if="currentStep === 1" class="avatar-options">
            <text class="avatar-options__title">底色</text>
            <view class="avatar-swatches">
              <view
                v-for="color in manifest.coatColors"
                :key="color.id"
                class="avatar-swatch"
                :class="{ 'avatar-swatch--active': config.coatColor === color.value }"
                @tap="config.coatColor = color.value"
              >
                <view
                  class="avatar-swatch__color"
                  :style="{ background: color.value }"
                />
                <text>{{ color.name }}</text>
              </view>
            </view>

            <text class="avatar-options__title">花纹</text>
            <view class="avatar-chips">
              <view
                v-for="pattern in manifest.patterns"
                :key="pattern.id"
                class="avatar-chip"
                :class="{ 'avatar-chip--active': config.patternId === pattern.id }"
                @tap="config.patternId = pattern.id"
              >
                {{ pattern.name }}
              </view>
            </view>
          </view>

          <view v-else-if="currentStep === 2" class="avatar-options">
            <text class="avatar-options__title">眼睛颜色</text>
            <view class="avatar-swatches">
              <view
                v-for="color in manifest.eyeColors"
                :key="color.id"
                class="avatar-swatch"
                :class="{ 'avatar-swatch--active': config.eyeColor === color.value }"
                @tap="config.eyeColor = color.value"
              >
                <view
                  class="avatar-swatch__color"
                  :style="{ background: color.value }"
                />
                <text>{{ color.name }}</text>
              </view>
            </view>

            <text class="avatar-options__title">爪垫颜色</text>
            <view class="avatar-swatches">
              <view
                v-for="color in manifest.pawColors"
                :key="color.id"
                class="avatar-swatch"
                :class="{ 'avatar-swatch--active': config.pawColor === color.value }"
                @tap="config.pawColor = color.value"
              >
                <view
                  class="avatar-swatch__color"
                  :style="{ background: color.value }"
                />
                <text>{{ color.name }}</text>
              </view>
            </view>

            <template v-if="config.baseId === 'dog-corgi'">
              <text class="avatar-options__title">尾巴样式</text>
              <view class="avatar-chips">
                <view
                  v-for="tail in manifest.tails"
                  :key="tail.id"
                  class="avatar-chip"
                  :class="{ 'avatar-chip--active': config.tail === tail.id }"
                  @tap="config.tail = tail.id"
                >
                  {{ tail.name }}
                </view>
              </view>
            </template>
          </view>

          <view v-else class="avatar-options">
            <text class="avatar-options__title">形象摘要</text>
            <view class="avatar-summary">
              <view class="avatar-summary__row">
                <text>基底</text>
                <text>{{ selectedBase?.name }}</text>
              </view>
              <view class="avatar-summary__row">
                <text>底色</text>
                <text>{{ selectedCoatName }}</text>
              </view>
              <view class="avatar-summary__row">
                <text>花纹</text>
                <text>{{ selectedPatternName }}</text>
              </view>
              <view class="avatar-summary__row">
                <text>眼睛</text>
                <text>{{ selectedEyeName }}</text>
              </view>
              <view class="avatar-summary__row">
                <text>爪垫</text>
                <text>{{ selectedPawName }}</text>
              </view>
            </view>
            <text class="avatar-options__note">
              当前使用 Mock 资产，正式分层 PNG 和动画帧接入后无需修改编辑器流程。
            </text>
          </view>
        </view>
      </scroll-view>

      <view v-if="!isLoading && !errorMessage" class="avatar-editor__bottom pm-safe-bottom">
        <pm-button
          v-if="currentStep > 0"
          variant="ghost"
          @click="previousStep"
        >
          上一步
        </pm-button>
        <pm-button
          v-if="currentStep < steps.length - 1"
          block
          @click="nextStep"
        >
          下一步
        </pm-button>
        <pm-button
          v-else
          block
          :loading="isSaving"
          @click="save"
        >
          保存形象
        </pm-button>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { useAvatarEditor } from './useAvatarEditor'

const {
  manifest,
  currentStep,
  isLoading,
  isSaving,
  errorMessage,
  config,
  scrollHeight,
  selectedBase,
  selectedCoatName,
  selectedPatternName,
  selectedEyeName,
  selectedPawName,
  steps,
  selectBase,
  nextStep,
  previousStep,
  loadManifest,
  save,
} = useAvatarEditor()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
