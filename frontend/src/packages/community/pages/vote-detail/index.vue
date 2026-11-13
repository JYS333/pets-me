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
            <pm-icon name="more" :size="32" />
          </pm-button>
        </template>
      </pm-navbar>

      <scroll-view
        class="vote-detail__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="vote-detail__loading pm-container">
          <pm-skeleton width="30%" height="28" :radius="12" />
          <pm-skeleton width="92%" height="56" :radius="16" />
          <pm-skeleton width="100%" height="180" :radius="24" />
          <pm-skeleton width="100%" height="96" :radius="20" />
          <pm-skeleton width="100%" height="96" :radius="20" />
          <pm-skeleton width="100%" height="96" :radius="20" />
        </view>

        <view v-else-if="errorMessage" class="vote-detail__state pm-container">
          <pm-empty title="投票加载失败" :description="errorMessage">
            <pm-button @click="loadVote">重新加载</pm-button>
          </pm-empty>
        </view>
        <template v-else-if="vote">
          <view class="vote-detail__content pm-container pm-animate-fade-in">
            <view class="vote-detail__intro">
              <view class="vote-detail__eyebrow-row">
                <text class="pm-eyebrow">A SMALL QUESTION</text>
                <pm-tag
                  :label="showResults ? '查看结果' : '等你回答'"
                  :tone="showResults ? 'sage' : 'primary'"
                  size="small"
                  dot
                />
              </view>

              <text class="vote-detail__question">{{ vote.vote.question }}</text>

              <view
                class="vote-detail__author"
                aria-role="button"
                :aria-label="`查看${vote.author?.nickname}的个人主页`"
                @tap="openAuthorProfile"
              >
                <pm-avatar
                  :src="vote.author?.avatarUrl"
                  :name="vote.author?.nickname"
                  :size="60"
                />
                <view class="vote-detail__author-copy">
                  <text class="vote-detail__author-name">
                    {{ vote.author?.nickname }}
                  </text>
                  <text class="vote-detail__author-time">
                    {{ createdAtText }}
                  </text>
                </view>
                <pm-tag :label="`${vote.vote.totalVotes} 人参与`" variant="outline" />
                <pm-icon
                  name="arrow-left"
                  :size="22"
                  :rotate="180"
                  color="var(--pm-color-text-muted)"
                />
              </view>

              <view class="vote-detail__meta">
                <text>{{ deadlineText }}</text>
                <text aria-hidden="true">·</text>
                <text>单选</text>
                <text aria-hidden="true">·</text>
                <text>理由必填</text>
              </view>
            </view>

            <view
              class="vote-detail__options"
              :aria-role="showResults ? undefined : 'radiogroup'"
              aria-label="投票选项"
            >
              <view
                v-for="(option, index) in vote.vote.options"
                :key="option.id"
                class="vote-option"
                :class="{
                  'vote-option--selected': selectedOptionId === option.id,
                  'vote-option--result': showResults,
                }"
                :aria-role="showResults ? undefined : 'radio'"
                :aria-checked="selectedOptionId === option.id"
                :aria-disabled="showResults"
                @tap="selectOption(option)"
              >
                <view
                  v-if="showResults"
                  class="vote-option__progress"
                  :style="{ width: `${getOptionPercent(option)}%` }"
                />

                <view class="vote-option__marker">
                  <pm-icon
                    v-if="showResults && selectedOptionId === option.id"
                    name="checked-fill"
                    :size="32"
                    color="var(--pm-color-secondary-strong)"
                  />
                  <pm-icon
                    v-else-if="!showResults"
                    :name="selectedOptionId === option.id ? 'checked-fill' : 'unchecked'"
                    :size="34"
                    :color="selectedOptionId === option.id
                      ? 'var(--pm-color-primary)'
                      : 'var(--pm-color-text-muted)'"
                  />
                </view>

                <text class="vote-option__text">{{ option.text }}</text>
                <text v-if="showResults" class="vote-option__percent">
                  {{ getOptionPercent(option) }}%
                </text>
                <text v-else class="vote-option__letter">
                  {{ String.fromCharCode(65 + index) }}
                </text>
              </view>
            </view>

            <view v-if="!showResults" class="vote-detail__form">
              <pm-input
                v-model="reason"
                label="说说你的理由"
                placeholder="你的经验，可能正好帮到另一个主人。"
                textarea
                :maxlength="200"
                :required="true"
                :error="reasonError"
                :hint="`${reason.length}/200`"
              />

              <view v-if="submitError" class="vote-detail__notice" role="alert">
                <pm-icon name="alert-circle" :size="30" />
                <text>{{ submitError }}</text>
              </view>

              <text class="vote-detail__form-note">
                投票后可查看结果和大家的理由。
              </text>
            </view>

            <view v-else class="vote-detail__results">
              <view class="vote-detail__notice vote-detail__notice--success">
                <pm-icon
                  :name="isExpired ? 'calendar' : 'checked'"
                  :size="30"
                />
                <text>
                  {{ isExpired
                    ? '投票已截止，感谢每一份认真回答。'
                    : '已收到你的选择。每一种经验，都能帮到另一个主人。' }}
                </text>
              </view>

              <view class="vote-detail__section-heading">
                <text>大家这样说</text>
                <text>{{ reasonCount }} 条理由</text>
              </view>

              <view
                v-if="reasonLoadStatus === 'loading' && !reasons.length"
                class="vote-detail__reason-loading"
              >
                <pm-skeleton width="100%" height="136" :radius="24" />
                <pm-skeleton width="100%" height="136" :radius="24" />
              </view>

              <view
                v-else-if="reasonLoadStatus === 'error' && !reasons.length"
                class="vote-detail__reason-error"
              >
                <text>理由暂时加载失败，投票结果已保留。</text>
                <pm-button size="small" variant="secondary" @click="loadMoreReasons">
                  重新加载理由
                </pm-button>
              </view>

              <pm-empty
                v-else-if="!reasons.length"
                compact
                title="暂时还没有公开理由"
                description="稍后再来看看大家的经验。"
              />

              <view v-else class="vote-detail__reason-list">
                <view
                  v-for="reasonItem in reasons"
                  :key="reasonItem.id"
                  class="reason-item"
                >
                  <view class="reason-item__author">
                    <pm-avatar
                      :src="reasonItem.user?.avatarUrl"
                      :name="reasonItem.user?.nickname"
                      :size="56"
                    />
                    <text class="reason-item__name">
                      {{ reasonItem.user?.nickname }}
                    </text>
                  </view>
                  <text class="reason-item__text">
                    {{ reasonItem.reason }}
                  </text>
                  <text class="reason-item__option">
                    选择了「{{ reasonItem.optionText }}」
                  </text>
                </view>

                <pm-load-more
                  :status="reasonLoadStatus"
                  @retry="loadMoreReasons"
                />
              </view>
            </view>
          </view>

          <pm-footer>
            <pm-button
              block
              :loading="isSubmitting"
              :disabled="showResults"
              @click="submit"
            >
              {{ isExpired
                ? '投票已截止'
                : showResults
                  ? '已投票 · 谢谢你的认真回答'
                  : '提交投票' }}
            </pm-button>
          </pm-footer>
        </template>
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
  submitError,
  isLoading,
  isSubmitting,
  errorMessage,
  isMoreVisible,
  moreActions,
  isExpired,
  showResults,
  reasonCount,
  deadlineText,
  createdAtText,
  reasonLoadStatus,
  loadVote,
  selectOption,
  getOptionPercent,
  submit,
  loadMoreReasons,
  handleMoreAction,
  openAuthorProfile,
} = useVoteDetail()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
