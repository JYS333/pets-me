<template>
  <app-shell>
    <view class="profile-votes pm-page">
      <pm-navbar title="我的投票" />

      <view class="profile-votes__content pm-container">
        <pm-empty
          v-if="!hasAccess"
          title="登录后查看我的投票"
          description="你发起和参与过的投票会显示在这里。"
        >
          <pm-button @click="requestAccess">登录</pm-button>
        </pm-empty>

        <view v-else-if="isLoading" class="profile-votes__loading">
          <pm-skeleton width="100%" height="200" :radius="24" />
          <pm-skeleton width="100%" height="200" :radius="24" />
        </view>

        <pm-empty
          v-else-if="!votes.length"
          title="还没有投票"
          description="发起一个问题，听听大家的建议。"
        />

        <view v-else class="profile-votes__list">
          <view
            v-for="voteItem in votes"
            :key="voteItem.id"
            class="vote-row"
            @tap="openVote(voteItem)"
          >
            <view class="vote-row__top">
              <pm-tag
                :label="voteItem.vote.hasVoted ? '已参与' : '我发起的'"
                :tone="voteItem.vote.hasVoted ? 'success' : 'primary'"
                size="small"
              />
              <text>{{ voteItem.vote.totalVotes }} 人参与</text>
            </view>
            <text class="vote-row__question">{{ voteItem.vote.question }}</text>
            <view class="vote-row__footer">
              <text>{{ voteItem.vote.options.length }} 个选项</text>
              <text>{{ deadlineLabel(voteItem.vote.endsAt) }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { fetchMyVotes } from '@/service/vote'
import { formatDate } from '@/utils/format'

const hasAccess = ref(false)
const isLoading = ref(true)
const votes = ref([])

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  loadVotes()
}

async function loadVotes() {
  isLoading.value = true
  try {
    votes.value = await fetchMyVotes()
  } catch (error) {
    uni.$showToast(error?.message || '投票加载失败')
  } finally {
    isLoading.value = false
  }
}

function deadlineLabel(endsAt) {
  return new Date(endsAt).getTime() <= Date.now()
    ? '已截止'
    : `${formatDate(endsAt, 'MM.DD HH:mm')} 截止`
}

function openVote(voteItem) {
  uni.$router.navigateTo({
    url: `/packages/community/pages/vote-detail/index?voteId=${voteItem.id}`,
  })
}

requestAccess()
</script>

<style lang="scss" scoped>
.profile-votes {
  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }

  &__loading,
  &__list {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
  }
}

.vote-row {
  padding: var(--pm-space-5);
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &__top,
  &__footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }

  &__question {
    display: block;
    margin: var(--pm-space-3) 0;
    color: var(--pm-color-text);
    font-size: 29rpx;
    font-weight: 650;
    line-height: 1.5;
  }
}
</style>
