<template>
  <app-shell>
    <view class="profile-votes pm-page">
      <pm-navbar title="我的投票">
        <template #right>
          <profile-nav-summary
            v-if="hasAccess"
            :items="voteNavStats"
            :label="voteNavLabel"
          />
        </template>
      </pm-navbar>

      <scroll-view
        class="profile-votes__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="profile-votes__content pm-container pm-animate-fade-in">
          <pm-page-heading
            embedded
            eyebrow="MY QUESTIONS"
            title="答案，"
            accent="一起讨论"
          />
          <text class="profile-votes__subtitle">
            我发起的提问，与认真做过的选择。
          </text>

          <view class="profile-votes__tabs">
            <pm-tabs
              class="profile-votes__tab-list"
              :model-value="activeTab"
              :items="voteHistoryTabs"
              @change="selectTab($event.value)"
            />
            <pm-button
              class="profile-votes__publish"
              size="compact"
              icon="publish"
              @click="createVote"
            >
              去发布
            </pm-button>
          </view>

          <view v-if="!hasAccess" class="profile-votes__state">
            <pm-empty
              title="登录后，查看你的投票"
              description="发起和参与过的投票会显示在这里。"
            >
              <pm-button @click="requestAccess">登录后查看</pm-button>
            </pm-empty>
          </view>

          <view
            v-else-if="!hasLoaded && isLoading"
            class="profile-votes__loading"
          >
            <pm-skeleton width="100%" height="200" :radius="24" />
            <pm-skeleton width="100%" height="200" :radius="24" />
          </view>

          <view
            v-else-if="!hasLoaded && errorMessage"
            class="profile-votes__state"
          >
            <pm-empty title="投票加载失败" :description="errorMessage">
              <pm-button icon="retry" @click="loadVotes()">
                重新加载
              </pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="hasLoaded && !votes.length"
            :title="emptyTitle"
            :description="emptyDescription"
          />

          <view v-else-if="hasLoaded" class="profile-votes__list">
            <profile-vote-list
              :items="votes"
              :show-review-status="activeTab === 'published'"
              @open="openVote"
              @longpress="handleTabLongPress"
            />
          </view>
        </view>
      </scroll-view>

      <pm-modal
        v-model="isDeleteModalVisible"
        :title="deleteModalTitle"
        :content="deleteModalContent"
        confirm-text="确认删除"
        cancel-text="取消"
        danger
        :loading="isDeleting"
        :cancel-disabled="isDeleting"
        @confirm="confirmDelete"
        @cancel="resetDeleteState"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ProfileNavSummary from '@/components/business/profile-nav-summary/index.vue'
import ProfileVoteList from '@/components/business/profile-vote-list/index.vue'
import {
  useVoteHistory,
  voteHistoryTabs,
} from './useVoteHistory'

const {
  hasAccess,
  activeTab,
  contentHeight,
  votes,
  isLoading,
  hasLoaded,
  errorMessage,
  voteNavStats,
  voteNavLabel,
  emptyTitle,
  emptyDescription,
  isDeleteModalVisible,
  isDeleting,
  deleteModalTitle,
  deleteModalContent,
  requestAccess,
  selectTab,
  loadVotes,
  openVote,
  handleTabLongPress,
  createVote,
  confirmDelete,
  resetDeleteState,
} = useVoteHistory()
</script>

<style lang="scss" scoped>
.profile-votes {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__subtitle {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__tabs {
    display: flex;
    align-items: center;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-4);
  }

  &__tab-list {
    min-width: 0;
    flex: 1;
  }

  &__publish {
    flex: 0 0 auto;
  }

  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading,
  &__list {
    margin-top: var(--pm-space-6);
  }
}
</style>
