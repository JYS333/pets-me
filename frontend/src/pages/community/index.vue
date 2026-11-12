<template>
  <app-shell>
    <view class="community pm-page">
      <pm-navbar title="社区" :show-back="false">
        <template #right>
          <pm-button
            icon-only
            variant="ghost"
            aria-label="搜索社区"
            @click="openSearch"
          >
            <view class="search-mark" aria-hidden="true">
              <view class="search-mark__lens" />
              <view class="search-mark__handle" />
            </view>
          </pm-button>
        </template>
      </pm-navbar>

      <view
        class="community__main"
        :style="{ height: viewportHeight }"
      >
        <view class="community__toolbar">
          <scroll-view
            class="community__categories"
            scroll-x
            :show-scrollbar="false"
          >
            <view class="community__category-track">
              <view
                v-for="category in categoryItems"
                :key="category.value"
                class="community__category"
                :class="{
                  'community__category--active': selectedCategory === category.value,
                }"
                @tap="selectedCategory = category.value"
              >
                {{ category.label }}
              </view>
            </view>
          </scroll-view>

          <view
            class="community__filter"
            :class="{ 'community__filter--active': selectedSort !== 'recommended' }"
            aria-role="button"
            aria-label="打开筛选"
            @tap="isFilterVisible = true"
          >
            <view class="filter-mark" aria-hidden="true">
              <view class="filter-mark__line filter-mark__line--wide" />
              <view class="filter-mark__line filter-mark__line--medium" />
              <view class="filter-mark__line filter-mark__line--short" />
            </view>
            <text>{{ selectedSortLabel }}</text>
          </view>
        </view>

        <view class="community__feed">
          <view v-if="isInitialLoading" class="feed-loading">
            <view class="feed-loading__column">
              <pm-skeleton height="360" :radius="24" />
              <pm-skeleton height="280" :radius="24" />
            </view>
            <view class="feed-loading__column">
              <pm-skeleton height="280" :radius="24" />
              <pm-skeleton height="360" :radius="24" />
            </view>
          </view>

          <view v-else-if="initialError" class="feed-state">
            <pm-empty title="社区内容加载失败" :description="initialError">
              <pm-button @click="loadFeed({ reset: true })">
                重新加载
              </pm-button>
            </pm-empty>
          </view>

          <view v-else-if="!feedItems.length" class="feed-state">
            <pm-empty
              title="还没有社区内容"
              description="换个分类看看，或者发布第一篇宠物日常。"
            />
          </view>

          <virtual-feed
            v-else
            ref="virtualFeed"
            :items="feedItems"
            height="100%"
            :refreshing="isRefreshing"
            @load-more="loadMore"
            @refresh="refreshFeed"
          >
            <template #item="{ item }">
              <feed-vote-card
                v-if="item.cardType === 'vote'"
                :item="item"
                @open="openDetail"
              />
              <feed-post-card
                v-else
                :item="item"
                @open="openDetail"
                @like="handleLike"
              />
            </template>

            <template #footer>
              <pm-load-more
                :status="loadStatus"
                @retry="loadMore"
              />
            </template>
          </virtual-feed>
        </view>
      </view>

      <pm-filter-sheet
        v-model="isFilterVisible"
        :groups="filterGroups"
        :value="filterValue"
        @confirm="applyFilters"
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
  categoryItems,
  filterGroups,
  virtualFeed,
  selectedCategory,
  selectedSort,
  isFilterVisible,
  feedItems,
  isInitialLoading,
  isRefreshing,
  initialError,
  viewportHeight,
  loadStatus,
  selectedSortLabel,
  filterValue,
  loadFeed,
  loadMore,
  refreshFeed,
  applyFilters,
  openSearch,
  openDetail,
  handleLike,
} = useCommunityFeed()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
