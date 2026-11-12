<template>
  <app-shell>
    <view class="vote-detail pm-page">
      <pm-navbar title="投票">
        <template #right>
          <pm-button
            icon-only
            variant="ghost"
            aria-label="更多操作"
            @click="isMoreVisible = true"
          >
            <view class="more-mark" aria-hidden="true">
              <view v-for="index in 3" :key="index" class="more-mark__dot" />
            </view>
          </pm-button>
        </template>
      </pm-navbar>

      <view v-if="isLoading" class="vote-detail__loading pm-container">
        <pm-skeleton width="80%" height="54" :radius="16" />
        <pm-skeleton width="100%" height="96" :radius="20" />
        <pm-skeleton width="100%" height="96" :radius="20" />
      </view>

      <view v-else-if="errorMessage" class="vote-detail__state pm-container">
        <pm-empty title="投票加载失败" :description="errorMessage">
          <pm-button @click="loadVote">重新加载</pm-button>
        </pm-empty>
      </view>

      <scroll-view
        v-else-if="vote"
        class="vote-detail__scroll"
        scroll-y
        :style="{ height: contentHeight }"
      >
        <view class="vote-detail__content pm-container">
          <view class="vote-detail__meta">
            <pm-tag
              :label="showResults ? '查看结果' : '等待你的选择'"
              :tone="showResults ? 'sage' : 'primary'"
              size="small"
              dot
            />
            <text class="vote-detail__deadline">{{ deadlineText }}</text>
          </view>

          <text class="vote-detail__question">{{ vote.vote.question }}</text>
          <view class="vote-detail__author">
            <pm-avatar
              :src="vote.author?.avatarUrl"
              :name="vote.author?.nickname"
              :size="60"
            />
            <text>{{ vote.author?.nickname }}</text>
            <text class="vote-detail__dot">·</text>
            <text>{{ vote.vote.totalVotes }} 人参与</text>
          </view>

          <view class="vote-detail__options">
            <view
              v-for="option in vote.vote.options"
              :key="option.id"
              class="vote-option"
              :class="{
                'vote-option--selected': selectedOptionId === option.id,
                'vote-option--result': showResults,
              }"
              :aria-role="showResults ? undefined : 'radio'"
              :aria-checked="selectedOptionId === option.id"
              @tap="selectOption(option)"
            >
              <view
                v-if="showResults"
                class="vote-option__progress"
                :style="{ width: `${getOptionPercent(option)}%` }"
              />
              <view
                v-if="!showResults"
                class="vote-option__radio"
                :class="{
                  'vote-option__radio--checked': selectedOptionId === option.id,
                }"
              />
              <text class="vote-option__text">{{ option.text }}</text>
              <text v-if="showResults" class="vote-option__percent">
                {{ getOptionPercent(option) }}%
              </text>
            </view>
          </view>

          <view v-if="!showResults" class="vote-detail__form">
            <pm-input
              v-model="reason"
              label="说说你的理由"
              placeholder="你的经验可能正好帮到对方"
              textarea
              :maxlength="200"
              :required="true"
              :error="reasonError"
              :hint="`${reason.length}/200`"
            />
            <pm-button
              block
              :loading="isSubmitting"
              :disabled="isExpired"
              @click="submit"
            >
              {{ isExpired ? '投票已截止' : '提交投票' }}
            </pm-button>
          </view>

          <view v-if="showResults" class="vote-detail__reasons">
            <view class="vote-detail__section-heading">
              <text>大家怎么说</text>
              <text>{{ reasonCount }} 条理由</text>
            </view>

            <view
              v-for="reasonItem in reasons"
              :key="reasonItem.id"
              class="reason-card"
            >
              <view class="reason-card__author">
                <pm-avatar
                  :src="reasonItem.user?.avatarUrl"
                  :name="reasonItem.user?.nickname"
                  :size="64"
                />
                <view class="reason-card__author-copy">
                  <text class="reason-card__name">
                    {{ reasonItem.user?.nickname }}
                  </text>
                  <text class="reason-card__option">
                    选择了「{{ reasonItem.optionText }}」
                  </text>
                </view>
              </view>
              <text class="reason-card__text">{{ reasonItem.reason }}</text>
            </view>

            <pm-load-more
              :status="reasonLoadStatus"
              @retry="loadMoreReasons"
            />
          </view>
        </view>
      </scroll-view>

      <pm-action-sheet
        v-model="isMoreVisible"
        title="更多操作"
        :actions="moreActions"
        @select="handleMoreAction"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { useVoteDetail } from './useVoteDetail'

const {
  contentHeight,
  vote,
  reasons,
  selectedOptionId,
  reason,
  reasonError,
  isLoading,
  isSubmitting,
  errorMessage,
  isMoreVisible,
  moreActions,
  isExpired,
  showResults,
  reasonCount,
  deadlineText,
  reasonLoadStatus,
  loadVote,
  selectOption,
  getOptionPercent,
  submit,
  loadMoreReasons,
  handleMoreAction,
} = useVoteDetail()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
