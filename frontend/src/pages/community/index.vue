<template>
  <app-shell>
    <view class="community pm-page">
      <pm-navbar :show-back="false" align="start">
        <template #title>
          <view class="community__brand pm-font-serif">Pets Me<span class="community__brand_span">.</span></view>
        </template>
        <template #right>
          <pm-button
            icon-only
            variant="bare"
            aria-label="查看宠物人气榜"
            @click="openRanking"
          >
            <pm-icon name="vote" :size="32" />
          </pm-button>
          <pm-button
            icon-only
            variant="bare"
            aria-label="搜索社区"
            @click="openSearch"
          >
            <pm-icon name="search" :size="32" />
          </pm-button>
        </template>
      </pm-navbar>

      <view
        class="community__intro"
        :class="{ 'community__intro--compact': isHeaderCompact }"
      >
        <pm-page-heading
          embedded
          eyebrow="THE LITTLE THINGS, TOGETHER"
          title="小世界，"
          accent="大陪伴。"
        />
      </view>

      <view class="community__toolbar">
        <pm-tabs
          class="community__tabs"
          :model-value="activeContentType"
          :items="communityTabs"
          @change="selectContentType($event.value)"
        />

        <view
          class="community__filter pm-inline-text pm-inline-text--sm"
          :class="{ 'community__filter--active': filterCount }"
          role="button"
          aria-label="打开筛选"
          @tap="isFilterVisible = true"
        >
          <pm-icon name="filter" :size="32" />
          <text>筛选</text>
          <text v-if="filterCount" class="community__filter-count">
            {{ filterCount }}
          </text>
        </view>
      </view>

      <view
        class="community__viewport"
        @touchstart="handleTouchStart"
        @touchend="handleTouchEnd"
      >
        <view
          class="community__deck"
          :class="{ 'community__deck--votes': activeContentType === 'vote' }"
        >
          <view
            class="community__panel community__panel--posts"
            :class="{ 'community__panel--active': activeContentType === 'post' }"
            :aria-hidden="activeContentType !== 'post'"
          >
            <view v-if="postStream.isInitialLoading" class="community__loading">
              <view class="community__skeleton-column">
                <pm-skeleton height="380" :radius="28" />
                <pm-skeleton height="280" :radius="28" />
              </view>
              <view class="community__skeleton-column">
                <pm-skeleton height="280" :radius="28" />
                <pm-skeleton height="380" :radius="28" />
              </view>
            </view>

            <view v-else-if="postStream.initialError" class="community__state">
              <pm-empty
                title="社区内容加载失败"
                :description="postStream.initialError"
              >
                <pm-button @click="retryActiveStream">重新加载</pm-button>
              </pm-empty>
            </view>

            <view
              v-else-if="!postStream.items.length"
              class="community__state"
            >
              <pm-empty
                :title="activeEmptyTitle"
                :description="activeEmptyText"
              />
            </view>

            <virtual-feed
              v-else
              ref="postViewport"
              :items="postStream.items"
              height="100%"
              layout-mode="grid"
              divided
              :refreshing="postStream.isRefreshing"
              @open="openDetail"
              @like="handleLike"
              @author="openAuthor"
              @load-more="loadMore"
              @refresh="refreshActiveStream"
              @scroll="handleFeedScroll('post', $event)"
            >
              <template #footer>
                <view class="community__feed-footer">
                  <pm-load-more
                    :status="postLoadStatus"
                    @retry="loadMore"
                  />
                  <view class="community__feed-safe-area" aria-hidden="true" />
                </view>
              </template>
            </virtual-feed>
          </view>

          <view
            class="community__panel community__panel--votes"
            :class="{ 'community__panel--active': activeContentType === 'vote' }"
            :aria-hidden="activeContentType !== 'vote'"
          >
            <view v-if="voteStream.isInitialLoading" class="community__loading">
              <pm-skeleton height="400" :radius="28" />
              <pm-skeleton height="400" :radius="28" />
            </view>

            <view v-else-if="voteStream.initialError" class="community__state">
              <pm-empty
                title="投票加载失败"
                :description="voteStream.initialError"
              >
                <pm-button @click="retryActiveStream">重新加载</pm-button>
              </pm-empty>
            </view>

            <view v-else-if="!voteStream.items.length" class="community__state">
              <pm-empty
                :title="activeEmptyTitle"
                :description="activeEmptyText"
              />
            </view>

            <virtual-feed
              v-else
              ref="voteViewport"
              :items="voteLayoutItems"
              height="100%"
              layout-mode="list"
              :voting-item-id="votingItemId"
              :refreshing="voteStream.isRefreshing"
              @open="openDetail"
              @author="openAuthor"
              @vote="handleInlineVote"
              @menu="openVoteMenu"
              @load-more="loadMore"
              @refresh="refreshActiveStream"
              @scroll="handleFeedScroll('vote', $event)"
            >
              <template #footer>
                <view class="community__feed-footer">
                  <pm-load-more
                    :status="voteLoadStatus"
                    @retry="loadMore"
                  />
                  <view class="community__feed-safe-area" aria-hidden="true" />
                </view>
              </template>
            </virtual-feed>
          </view>
        </view>
      </view>

      <pm-filter-sheet
        v-model="isFilterVisible"
        :groups="filterGroups"
        :value="activeFilterValue"
        @confirm="applyFilters"
      />

      <pm-action-sheet
        v-model="isVoteMenuVisible"
        title="更多操作"
        :actions="voteMenuActions"
        @select="handleVoteMenuAction"
      />

    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import VirtualFeed from '@/components/business/virtual-feed/index.vue'
import { useCommunityFeed } from './useCommunityFeed'

const {
  communityTabs,
  filterGroups,
  postViewport,
  voteViewport,
  postStream,
  voteStream,
  voteLayoutItems,
  activeContentType,
  activeFilterValue,
  activeEmptyTitle,
  activeEmptyText,
  filterCount,
  postLoadStatus,
  voteLoadStatus,
  isFilterVisible,
  isVoteMenuVisible,
  voteMenuActions,
  isHeaderCompact,
  votingItemId,
  selectContentType,
  handleFeedScroll,
  handleTouchStart,
  handleTouchEnd,
  applyFilters,
  retryActiveStream,
  loadMore,
  refreshActiveStream,
  openSearch,
  openRanking,
  openDetail,
  openAuthor,
  openVoteMenu,
  handleVoteMenuAction,
  handleLike,
  handleInlineVote,
} = useCommunityFeed()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
