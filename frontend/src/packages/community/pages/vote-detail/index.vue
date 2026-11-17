<template>
  <app-shell>
    <view class="vote-detail pm-page">
      <pm-navbar>
        <template #title>
          <view
            v-if="vote"
            class="vote-detail__nav-author"
            aria-role="button"
            :aria-label="`查看${vote.author?.nickname}的个人主页`"
            @tap.stop="openAuthorProfile"
          >
            <pm-avatar
              :src="vote.author?.avatarUrl"
              :name="vote.author?.nickname"
              :size="52"
              :show-skeleton="false"
            />
            <text class="vote-detail__nav-author-name pm-fs-26 pm-lh-36">
              {{ vote.author?.nickname }}
            </text>
          </view>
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
            <pm-button icon="retry" @click="loadVote">重新加载</pm-button>
          </pm-empty>
        </view>
        <template v-else-if="vote">
          <view class="vote-detail__content pm-container pm-animate-fade-in">
            <view class="vote-detail__intro">
              <text class="vote-detail__question pm-type-title-relaxed">
                {{ vote.vote.question }}
              </text>

              <view class="vote-detail__meta">
                <view class="vote-detail__meta-left">
                  <text>{{ createdAtText }}</text>
                  <text>{{ deadlineText }} · 单选</text>
                </view>
                <text class="vote-detail__participation">
                  {{ vote.vote.totalVotes }} 人参与
                </text>
              </view>
            </view>

            <view
              v-if="voteImages.length"
              class="vote-detail__images"
              :class="{
                'vote-detail__images--single': voteImages.length === 1,
                'vote-detail__images--double': voteImages.length === 2,
                'vote-detail__images--triple': voteImages.length >= 3,
              }"
            >
              <view
                v-for="(image, index) in voteImages"
                :key="image.url"
                class="vote-detail__image-item"
                aria-role="button"
                :aria-label="`预览投票图片 ${index + 1}`"
                @tap="previewVoteImage(index)"
              >
                <pm-image
                  :src="image.url"
                  width="100%"
                  height="100%"
                  :radius="20"
                  mode="aspectFill"
                  :image-label="`投票图片 ${index + 1}`"
                  :retryable="true"
                />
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
                      ? 'var(--pm-color-secondary-strong)'
                      : 'var(--pm-color-text-muted)'"
                  />
                </view>

                <text class="vote-option__text pm-type-body">{{ option.text }}</text>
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
                <pm-button
                  size="small"
                  variant="secondary"
                  icon="retry"
                  @click="loadMoreReasons"
                >重新加载理由</pm-button>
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
                  <text class="reason-item__text pm-type-body-relaxed">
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
            <view class="vote-detail__submit-wrap">
              <pm-button
                block
                :icon="!isExpired && !showResults ? 'vote' : ''"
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
            </view>
          </pm-footer>
        </template>
      </scroll-view>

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
  submitError,
  isLoading,
  isSubmitting,
  errorMessage,
  isExpired,
  showResults,
  reasonCount,
  voteImages,
  deadlineText,
  createdAtText,
  reasonLoadStatus,
  loadVote,
  selectOption,
  getOptionPercent,
  previewVoteImage,
  submit,
  loadMoreReasons,
  openAuthorProfile,
} = useVoteDetail()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
