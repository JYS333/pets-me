<template>
  <app-shell>
    <view class="mbti-test pm-page">
      <pm-navbar
        :title="stage === 'question' ? `了解 ${pet?.name || '它'} 的性格` : '宠物性格测试'"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="mbti-test__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="stage === 'loading'" class="mbti-test__state pm-container">
          <pm-skeleton width="72%" height="82" :radius="18" />
          <pm-skeleton width="100%" height="360" :radius="32" />
          <pm-skeleton width="100%" height="120" :radius="24" />
          <pm-loading text="正在准备题目" />
        </view>

        <view
          v-else-if="stage === 'error'"
          class="mbti-test__state pm-container"
        >
          <pm-empty title="测试暂时无法开始" :description="errorMessage">
            <pm-button icon="retry" @click="loadPage">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="stage === 'intro'"
          class="mbti-test__content pm-container pm-animate-fade-in"
        >
          <pm-page-heading
            embedded
            eyebrow="A SMALL PORTRAIT, MADE BY YOU"
            title="小性格，"
            accent="更了解"
          />
          <text class="mbti-test__description">
            通过 16 道行为观察题，从精力、依恋、胆量和情绪四个维度，生成一份专属性格画像。
          </text>

          <view class="mbti-test__facts">
            <view class="mbti-test__fact">
              <text class="mbti-test__fact-value">16</text>
              <text class="mbti-test__fact-label">道基础题</text>
            </view>
            <view class="mbti-test__fact">
              <text class="mbti-test__fact-value">4</text>
              <text class="mbti-test__fact-label">个性格维度</text>
            </view>
            <view class="mbti-test__fact">
              <text class="mbti-test__fact-value">约 2</text>
              <text class="mbti-test__fact-label">分钟完成</text>
            </view>
          </view>

          <view class="mbti-test__notice">
            <pm-icon name="tips" :size="28" />
            <text>
              请按它平时的真实表现作答。退出后本次进度不会保留，但可以随时重新测试。
            </text>
          </view>
        </view>

        <view
          v-else-if="stage === 'question' && currentQuestion"
          class="mbti-test__question-wrap pm-container pm-animate-fade-in"
        >
          <view class="mbti-test__progress">
            <view class="mbti-test__progress-meta">
              <text v-if="isTieBreaker">平局决胜题</text>
              <text v-else>第 {{ questionNumber }} / {{ questionTotal }} 题</text>
              <text>{{ progress }}%</text>
            </view>
            <view class="mbti-test__progress-track">
              <view
                class="mbti-test__progress-value"
                :style="{ width: `${progress}%` }"
              />
            </view>
          </view>

          <text class="mbti-test__question">
            {{ currentQuestion.question }}
          </text>

          <view class="mbti-test__options">
            <view
              v-for="(option, index) in currentQuestion.options"
              :key="option.optionId"
              class="mbti-test__option"
              :class="{
                'mbti-test__option--selected':
                  currentAnswer?.optionId === option.optionId,
              }"
              aria-role="radio"
              :aria-label="option.text"
              :aria-checked="currentAnswer?.optionId === option.optionId"
              @tap="answerQuestion(option)"
            >
              <text class="mbti-test__option-index">
                {{ String.fromCharCode(65 + index) }}
              </text>
              <text>{{ option.text }}</text>
            </view>
          </view>
        </view>

        <view
          v-else-if="stage === 'saving'"
          class="mbti-test__saving pm-container"
          :style="{ minHeight: contentHeight }"
        >
          <pm-loading text="正在生成专属画像" />
        </view>

        <view
          v-else-if="stage === 'save-error'"
          class="mbti-test__state pm-container"
        >
          <pm-empty
            title="结果上传失败"
            :description="submitError"
          >
            <pm-button icon="upload" @click="retrySave">重新上传</pm-button>
          </pm-empty>
        </view>
      </scroll-view>

      <pm-footer v-if="stage === 'intro' || stage === 'question'">
        <view v-if="stage === 'intro'" class="mbti-test__footer-action">
          <pm-button block icon="badge-check" @click="startTest">
            开始测试
          </pm-button>
        </view>
        <view v-else class="mbti-test__step-actions">
          <view class="mbti-test__step-action">
            <pm-button
              block
              variant="ghost"
              icon="arrow-left"
              :disabled="questionNumber === 1 || isAdvancing"
              @click="goPrevious"
            >
              上一题
            </pm-button>
          </view>
          <view class="mbti-test__step-action">
            <pm-button
              block
              icon="arrow-left"
              :icon-rotate="180"
              :disabled="!currentAnswer || isAdvancing"
              @click="goNext"
            >
              下一题
            </pm-button>
          </view>
        </view>
      </pm-footer>

      <pm-modal
        v-model="isLeaveModalVisible"
        title="退出本次测试？"
        content="当前答题进度不会保存，下次需要从第一题重新开始。"
        confirm-text="退出测试"
        cancel-text="继续作答"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { useMbtiTest } from './useMbtiTest'

const {
  pet,
  stage,
  errorMessage,
  submitError,
  currentQuestion,
  currentAnswer,
  progress,
  isTieBreaker,
  questionNumber,
  questionTotal,
  contentHeight,
  isAdvancing,
  isLeaveModalVisible,
  loadPage,
  startTest,
  answerQuestion,
  goNext,
  goPrevious,
  retrySave,
  handleBack,
  confirmLeave,
} = useMbtiTest()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
