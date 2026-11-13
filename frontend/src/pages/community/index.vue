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
            variant="ghost"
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
        <text class="pm-eyebrow">THE LITTLE THINGS, TOGETHER</text>
        <view class="community__headline">
          <text>小生活，</text>
          <text class="community__headline-accent pm-font-lingxin">大陪伴。</text>
        </view>
        <text class="community__description">
          来看看，它们今天又把日子过成了什么样。
        </text>
      </view>

      <view class="community__toolbar">
        <view class="community__tabs" role="tablist" aria-label="社区内容">
          <view
            v-for="tab in communityTabs"
            :key="tab.value"
            class="community__tab"
            :class="{
              'community__tab--active': activeContentType === tab.value,
            }"
            role="tab"
            :aria-selected="activeContentType === tab.value"
            @tap="selectContentType(tab.value)"
          >
            {{ tab.label }}
          </view>
        </view>

        <view
          class="community__filter"
          :class="{ 'community__filter--active': filterCount }"
          role="button"
          aria-label="打开筛选"
          @tap="isFilterVisible = true"
        >
          <pm-icon name="filter" :size="28" />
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
              :refreshing="postStream.isRefreshing"
              @load-more="loadMore"
              @refresh="refreshActiveStream"
              @scroll="handleFeedScroll('post', $event)"
            >
              <template #item="{ item }">
                <feed-post-card
                  :item="item"
                  @open="openDetail"
                  @like="handleLike"
                  @author="openAuthor"
                />
              </template>
              <template #footer>
                <pm-load-more
                  :status="postLoadStatus"
                  @retry="loadMore"
                />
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
              :refreshing="voteStream.isRefreshing"
              @load-more="loadMore"
              @refresh="refreshActiveStream"
              @scroll="handleFeedScroll('vote', $event)"
            >
              <template #item="{ item }">
                <feed-vote-card
                  :item="item"
                  @open="openDetail"
                  @author="openAuthor"
                />
              </template>
              <template #footer>
                <pm-load-more
                  :status="voteLoadStatus"
                  @retry="loadMore"
                />
              </template>
            </virtual-feed>
          </view>
        </view>
      </view>

      <view
        class="community__publish"
        role="button"
        aria-label="发布动态或投票"
        @tap="isPublishMenuVisible = true"
      >
        <text class="community__publish-sign">+</text>
      </view>

      <pm-filter-sheet
        v-model="isFilterVisible"
        :groups="filterGroups"
        :value="activeFilterValue"
        @confirm="applyFilters"
      />

      <pm-action-sheet
        v-model="isPublishMenuVisible"
        title="发布新内容"
        :actions="publishActions"
        @select="handlePublishAction"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import FeedPostCard from '@/components/business/feed-post-card/index.vue'
import FeedVoteCard from '@/components/business/feed-vote-card/index.vue'
import VirtualFeed from '@/components/business/virtual-feed/index.vue'
import { useCommunityFeed } from './useCommunityFeed'

const {
  communityTabs,
  filterGroups,
  publishActions,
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
  isPublishMenuVisible,
  isHeaderCompact,
  selectContentType,
  handleFeedScroll,
  handleTouchStart,
  handleTouchEnd,
  applyFilters,
  retryActiveStream,
  loadMore,
  refreshActiveStream,
  openSearch,
  openDetail,
  openAuthor,
  handleLike,
  handlePublishAction,
} = useCommunityFeed()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
