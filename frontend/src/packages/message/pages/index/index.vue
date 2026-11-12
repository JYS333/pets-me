<template>
  <app-shell>
    <view class="message-page pm-page">
      <pm-navbar title="消息" />

      <view class="message-page__content pm-container">
        <view class="message-page__toolbar">
          <pm-tabs v-model="activeType" :items="tabs" />
          <view class="message-page__read" @tap="markAllRead">
            全部已读
          </view>
        </view>

        <pm-empty
          v-if="!hasAccess"
          title="登录后查看消息"
          description="互动、服务提醒和系统通知都会汇总在这里。"
        >
          <pm-button @click="requestAccess">登录</pm-button>
        </pm-empty>

        <view v-else-if="isLoading" class="message-page__loading">
          <pm-skeleton width="100%" height="140" :radius="24" />
          <pm-skeleton width="100%" height="140" :radius="24" />
        </view>

        <pm-empty
          v-else-if="!filteredMessages.length"
          title="暂时没有消息"
          description="新的互动和提醒会出现在这里。"
        />

        <view v-else class="message-list">
          <view
            v-for="message in filteredMessages"
            :key="message.id"
            class="message-card"
            :class="{ 'message-card--unread': !message.isRead }"
          >
            <view class="message-card__heading">
              <text class="message-card__title">{{ message.title }}</text>
              <text class="message-card__time">
                {{ formatDate(message.createdAt, 'MM.DD HH:mm') }}
              </text>
            </view>
            <text class="message-card__body">{{ message.body }}</text>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import {
  fetchMessages,
  markMessagesRead,
} from '@/service/message'
import { formatDate } from '@/utils/format'

const tabs = [
  { label: '全部', value: 'all' },
  { label: '互动', value: 'interaction' },
  { label: '服务', value: 'service' },
  { label: '系统', value: 'system' },
]
const activeType = ref('all')
const messages = ref([])
const hasAccess = ref(false)
const isLoading = ref(true)

const filteredMessages = computed(() =>
  activeType.value === 'all'
    ? messages.value
    : messages.value.filter(message => message.type === activeType.value),
)

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  await loadMessages()
}

async function loadMessages() {
  isLoading.value = true
  try {
    messages.value = await fetchMessages()
  } catch (error) {
    uni.$showToast(error?.message || '消息加载失败')
  } finally {
    isLoading.value = false
  }
}

async function markAllRead() {
  if (!messages.value.some(message => !message.isRead)) return
  try {
    await markMessagesRead('all')
    messages.value = messages.value.map(message => ({
      ...message,
      isRead: true,
    }))
    uni.$showToast('已全部标为已读')
  } catch (error) {
    uni.$showToast(error?.message || '操作失败')
  }
}

requestAccess()
</script>

<style lang="scss" scoped>
.message-page {
  &__content {
    padding-top: var(--pm-space-4);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }

  &__toolbar {
    display: flex;
    align-items: center;
    gap: var(--pm-space-3);
  }

  &__read {
    display: flex;
    min-width: 136rpx;
    min-height: var(--pm-control-height);
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
    color: var(--pm-color-primary-strong);
    font-size: 21rpx;
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-5);
  }
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);
  margin-top: var(--pm-space-5);
}

.message-card {
  padding: var(--pm-space-5);
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &--unread {
    border-color: var(--pm-color-primary-soft);
    background: linear-gradient(
      135deg,
      var(--pm-color-primary-soft),
      var(--pm-color-surface) 72%
    );
  }

  &__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-3);
  }

  &__title {
    min-width: 0;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: 27rpx;
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__time {
    flex: 0 0 auto;
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }

  &__body {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-secondary);
    font-size: 24rpx;
    line-height: 1.65;
  }
}
</style>
