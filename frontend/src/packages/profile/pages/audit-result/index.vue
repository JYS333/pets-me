<template>
  <app-shell>
    <view class="audit-result pm-page">
      <pm-navbar title="审核结果" />

      <scroll-view
        class="audit-result__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view
          v-if="!hasAccess"
          class="audit-result__state pm-container"
        >
          <pm-empty
            title="登录后查看审核结果"
            description="审核状态、驳回原因和修改入口仅对内容作者开放。"
          >
            <pm-button @click="requestAccess">登录后查看</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="isLoading"
          class="audit-result__state pm-container"
        >
          <pm-skeleton width="100%" height="220" :radius="24" />
          <pm-skeleton width="100%" height="160" :radius="24" />
        </view>

        <view
          v-else-if="errorMessage"
          class="audit-result__state pm-container"
        >
          <pm-empty title="审核结果加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadReview()">重新加载</pm-button>
          </pm-empty>
        </view>

        <view v-else-if="content" class="audit-result__content pm-container">
          <text class="pm-eyebrow">CONTENT REVIEW</text>
          <content-review-status
            class="audit-result__status"
            :status="reviewStatus"
          />
          <text class="audit-result__title pm-type-title-relaxed">
            {{ statusTitle }}
          </text>
          <text class="audit-result__description">
            {{ statusDescription }}
          </text>
          <text v-if="reviewedAtLabel" class="audit-result__time">
            审核时间 {{ reviewedAtLabel }}
          </text>

          <view
            v-if="reviewStatus === 'rejected'"
            class="audit-result__reason"
            role="alert"
          >
            <view class="audit-result__reason-heading">
              <pm-icon name="alert-circle" :size="30" />
              <text>驳回原因</text>
            </view>
            <text class="audit-result__reason-text">
              {{ reviewReason || '审核结果未返回具体原因，请稍后重试或联系客服。' }}
            </text>
          </view>

          <view class="audit-result__section">
            <view class="audit-result__section-heading">
              <text>{{ isPost ? '原帖子' : '原投票' }}</text>
              <text>修改重提沿用原内容</text>
            </view>
            <view class="review-content">
              <view
                v-if="contentImages.length"
                class="review-content__image"
              >
                <pm-image
                  :src="contentImages[0].url"
                  width="100%"
                  height="100%"
                  :radius="24"
                  :image-label="contentTitle"
                />
              </view>
              <view class="review-content__copy">
                <text class="review-content__title">{{ contentTitle }}</text>
                <view v-if="voteOptions.length" class="review-content__options">
                  <text
                    v-for="option in voteOptions"
                    :key="option.id"
                    class="review-content__option"
                  >
                    {{ option.text }}
                  </text>
                </view>
              </view>
            </view>
          </view>

          <pm-footer v-if="canResubmit || canOpenPublished">
            <pm-button
              v-if="canResubmit"
              block
              @click="editAndResubmit"
            >
              修改并重新提交
            </pm-button>
            <pm-button
              v-else
              block
              variant="secondary"
              @click="openPublishedContent"
            >
              查看已发布内容
            </pm-button>
          </pm-footer>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ContentReviewStatus from '@/components/business/content-review-status/index.vue'
import { useAuditResultPage } from './useAuditResultPage'

const {
  hasAccess,
  isLoading,
  errorMessage,
  contentHeight,
  content,
  isPost,
  reviewStatus,
  reviewReason,
  reviewedAtLabel,
  statusTitle,
  statusDescription,
  contentTitle,
  contentImages,
  voteOptions,
  canResubmit,
  canOpenPublished,
  loadReview,
  requestAccess,
  editAndResubmit,
  openPublishedContent,
} = useAuditResultPage()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
