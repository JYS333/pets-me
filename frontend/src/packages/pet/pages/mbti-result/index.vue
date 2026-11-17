<template>
  <app-shell>
    <view class="mbti-result pm-page">
      <pm-navbar title="性格画像" />

      <scroll-view
        class="mbti-result__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="mbti-result__state pm-container">
          <pm-skeleton width="100%" height="420" :radius="36" />
          <pm-skeleton width="70%" height="64" :radius="18" />
          <pm-skeleton width="100%" height="260" :radius="28" />
        </view>

        <view
          v-else-if="errorMessage"
          class="mbti-result__state pm-container"
        >
          <pm-empty title="画像加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadPage">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else
          class="mbti-result__content pm-container pm-animate-fade-in"
        >
          <template v-if="result">
            <view class="mbti-result__hero">
              <text class="mbti-result__eyebrow">
                {{ pet?.name }} · PET PERSONALITY
              </text>
              <text class="mbti-result__code">{{ result.typeCode }}</text>
              <text class="mbti-result__name">{{ result.typeName }}</text>
              <text class="mbti-result__portrait">
                {{ typeDefinition.portrait }}
              </text>
              <text class="mbti-result__tested-at">
                测试于 {{ selectedTestedAt }}
              </text>
            </view>

            <view class="mbti-result__section">
              <text class="mbti-result__section-title">四维倾向</text>
              <view class="mbti-result__dimensions">
                <view
                  v-for="dimension in dimensionRows"
                  :key="dimension.key"
                  class="mbti-result__dimension"
                >
                  <view class="mbti-result__dimension-meta">
                    <text>{{ dimension.label }}</text>
                    <text>
                      {{ dimension.selectedLabel }}
                      <text v-if="dimension.tieBreak"> · 决胜题</text>
                    </text>
                  </view>
                  <view class="mbti-result__dimension-track">
                    <view
                      class="mbti-result__dimension-value"
                      :style="{ width: `${dimension.percentage}%` }"
                    />
                  </view>
                  <view class="mbti-result__dimension-labels">
                    <text>{{ dimension.highLabel }} {{ dimension.percentage }}%</text>
                    <text>{{ dimension.lowLabel }} {{ 100 - dimension.percentage }}%</text>
                  </view>
                </view>
              </view>
            </view>

            <view class="mbti-result__section">
              <text class="mbti-result__section-title">画像与相处建议</text>
              <text class="mbti-result__portrait-text">
                {{ typeDefinition.portrait }}
              </text>
              <text class="mbti-result__advice">
                {{ typeDefinition.advice }}
              </text>
              <view class="mbti-result__tags">
                <pm-tag
                  v-for="tag in resultTags"
                  :key="tag"
                  :label="tag"
                  tone="sage"
                  size="small"
                />
              </view>
            </view>
          </template>

          <pm-empty
            v-else
            title="还没有性格画像"
            :description="isOwner
              ? '完成一次测试，把它的独特小性格留下来。'
              : '主人还没有为它完成性格测试。'"
          />
        </view>
      </scroll-view>

      <pm-footer v-if="!isLoading && !errorMessage && isOwner && isMbtiSupported">
        <view class="mbti-result__footer-action">
          <pm-button
            block
            :icon="result ? 'retry' : 'badge-check'"
            @click="openRetest"
          >
            {{ result ? '重新测试' : '开始测试' }}
          </pm-button>
        </view>
      </pm-footer>
    </view>
  </app-shell>
</template>

<script setup>
import { computed } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import { MBTI_RESULT_TYPES } from '@/constants/mbti'
import { useMbtiResult } from './useMbtiResult'

const {
  pet,
  result,
  selectedTestedAt,
  dimensionRows,
  isLoading,
  errorMessage,
  contentHeight,
  isOwner,
  isMbtiSupported,
  loadPage,
  openRetest,
} = useMbtiResult()

const resultTags = computed(
  () => MBTI_RESULT_TYPES[result.value?.bitKey]?.tags || [],
)
const typeDefinition = computed(
  () => MBTI_RESULT_TYPES[result.value?.bitKey] || {
    portrait: '',
    advice: '',
  },
)
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
