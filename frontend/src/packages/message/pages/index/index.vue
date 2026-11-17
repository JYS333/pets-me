<template>
  <app-shell>
    <view class="message-page pm-page">
      <pm-navbar title="消息" />

      <scroll-view
        class="message-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="message-page__content pm-animate-fade-in">
          <view class="message-page__toolbar pm-container">
            <pm-tabs v-model="activeType" :items="tabs"></pm-tabs>
            <view
              class="message-page__read"
              :class="{ 'message-page__read--disabled': !hasUnread || isMarkingRead }"
              aria-role="button"
              aria-label="全部标为已读"
              @tap="markAllRead"
            >
              <pm-icon
                v-if="!isMarkingRead"
                name="checked-fill"
                :size="24"
              />
              <pm-loading v-else :size="24" :text="''" />
              <text>{{ isMarkingRead ? '处理中' : '全部已读' }}</text>
            </view>
          </view>

          <view v-if="!hasAccess" class="message-page__state pm-container">
            <pm-empty
              title="登录后，接着看消息"
              description="互动和系统通知，会出现在这里。"
            >
              <template #icon>
                <pm-brand :size="34" />
              </template>
              <pm-button @click="requestAccess">登录后查看</pm-button>
            </pm-empty>
          </view>

          <view
            v-else-if="!hasLoaded && isLoading"
            class="message-page__loading pm-container"
          >
            <pm-skeleton width="100%" height="112" :radius="20" />
            <pm-skeleton width="100%" height="112" :radius="20" />
          </view>

          <view
            v-else-if="!hasLoaded && errorMessage"
            class="message-page__state pm-container"
          >
            <pm-empty title="消息加载失败" :description="errorMessage">
              <pm-button icon="retry" @click="loadMessages()">
                重新加载
              </pm-button>
            </pm-empty>
          </view>

          <view v-else-if="actionError" class="message-page__notice pm-container">
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ actionError }}</text>
          </view>

          <pm-empty
            v-if="hasAccess && hasLoaded && !filteredMessages.length"
            title="这里暂时很安静"
            description="新的互动和系统通知会出现在这里。"
          />

          <view
            v-else-if="hasAccess && hasLoaded"
            class="message-list pm-container"
          >
            <view
              v-for="message in filteredMessages"
              :key="message.id"
              class="message-item"
              aria-role="button"
              :aria-label="`${message.isRead ? '' : '未读消息：'}${message.title}`"
              hover-class="message-item--pressed"
              @tap="openMessage(message)"
            >
              <view class="message-item__icon" aria-hidden="true">
                <pm-icon :name="messageIcon(message.type)" :size="32" />
              </view>
              <view class="message-item__copy">
                <view class="message-item__heading">
                  <text class="message-item__title">{{ message.title }}</text>
                  <text
                    v-if="!message.isRead"
                    class="message-item__unread"
                  >
                    未读
                  </text>
                </view>
                <text class="message-item__body">{{ message.body }}</text>
                <text class="message-item__time">
                  {{ formatDate(message.createdAt, 'MM.DD HH:mm') }}
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { formatDate } from '@/utils/format'
import { useMessagesPage } from './useMessagesPage'

const {
  tabs,
  activeType,
  hasAccess,
  isLoading,
  hasLoaded,
  isMarkingRead,
  errorMessage,
  actionError,
  filteredMessages,
  hasUnread,
  contentHeight,
  requestAccess,
  loadMessages,
  markAllRead,
  messageIcon,
  openMessage,
} = useMessagesPage()
</script>

<style lang="scss" scoped>
.message-page {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-3);
    padding-bottom: var(--pm-space-8);
  }

  &__toolbar {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);

    pm-tabs {
      min-width: 0;
      flex: 1;
    }
  }

  &__read {
    display: flex;
    min-width: 128rpx;
    min-height: 88rpx;
    align-items: center;
    justify-content: center;
    gap: var(--pm-space-1);
    flex: 0 0 auto;
    color: var(--pm-color-secondary-strong);
    font-size: 21rpx;

    &--disabled {
      color: var(--pm-color-text-muted);
      opacity: 0.5;
    }
  }

  &__loading,
  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
  }

  &__notice {
    display: flex;
    align-items: flex-start;
    gap: var(--pm-space-2);
    margin-top: var(--pm-space-4);
    padding: var(--pm-space-4);
    color: var(--pm-color-danger);
    font-size: var(--pm-font-size-caption);
    line-height: 1.65;
    background: var(--pm-color-danger-soft);
    border-radius: var(--pm-radius-md);
  }
}

.message-list {
  display: flex;
  flex-direction: column;
  margin-top: var(--pm-space-5);
}

.message-item {
  display: flex;
  min-height: 136rpx;
  align-items: flex-start;
  gap: var(--pm-space-3);
  padding: var(--pm-space-4) 0;
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.55;
  }

  &__icon {
    display: flex;
    width: 72rpx;
    height: 72rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-secondary);
    background: var(--pm-color-secondary-soft);
    border-radius: 50%;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
  }

  &__heading {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
  }

  &__title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
  }

  &__unread {
    padding: 2rpx 8rpx;
    color: var(--pm-color-primary-strong);
    font-size: var(--pm-font-size-micro);
    background: var(--pm-color-primary-soft);
    border-radius: var(--pm-radius-tag);
  }

  &__body {
    margin-top: var(--pm-space-1);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body-small);
    line-height: 1.7;
  }

  &__time {
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }
}
</style>
