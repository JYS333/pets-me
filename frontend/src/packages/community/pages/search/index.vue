<template>
  <app-shell>
    <view class="search-page pm-page">
      <pm-navbar :show-back="false" align="start">
        <template #left>
          <pm-button
            icon-only
            variant="bare"
            aria-label="返回"
            @click="goBack"
          >
            <pm-icon name="arrow-left" :size="30" />
          </pm-button>
        </template>
        <template #title>
          <pm-search-bar
            class="search-page__search"
            v-model="query"
            :scope-label="searchTypeLabel"
            :scope-aria-label="`切换搜索类型，当前搜索${searchTypeLabel}`"
            :placeholder="searchPlaceholder"
            @scope-click="toggleSearchType"
            @search="handleSearch"
            @clear="resetSearch"
          />
        </template>
      </pm-navbar>

      <view class="search-page__main" :style="{ height: viewportHeight }">
        <view class="search-page__results">
          <view v-if="isLoading" class="search-page__loading">
            <pm-skeleton width="100%" height="420" :radius="28" />
            <pm-skeleton width="100%" height="420" :radius="28" />
          </view>

          <view v-else-if="errorMessage" class="search-page__state">
            <pm-empty
              title="搜索失败"
              :description="errorMessage"
              :show-icon="false"
            >
              <pm-button
                icon="search"
                @click="loadResults({ reset: true })"
              >
                重新搜索
              </pm-button>
            </pm-empty>
          </view>

          <view v-else-if="!hasSearched" class="search-page__state">
            <pm-empty
              :title="emptyTitle"
              :description="emptyDescription"
              :show-icon="false"
            />
          </view>

          <view v-else-if="!results.length" class="search-page__state">
            <pm-empty
              :title="`没有找到相关${searchTypeLabel}`"
              description="换一个关键词再试试。"
              :show-icon="false"
            />
          </view>

          <virtual-feed
            v-else
            :items="results"
            height="100%"
            @open="openDetail"
            @like="handleLike"
            @author="openAuthor"
            @load-more="loadMore"
          >
            <template #footer>
              <pm-load-more :status="loadStatus" @retry="loadMore" />
            </template>
          </virtual-feed>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import VirtualFeed from '@/components/business/virtual-feed/index.vue'
import { useSearchPage } from './useSearchPage'

const {
  query,
  results,
  hasSearched,
  isLoading,
  errorMessage,
  viewportHeight,
  searchTypeLabel,
  searchPlaceholder,
  emptyTitle,
  emptyDescription,
  loadStatus,
  loadResults,
  handleSearch,
  toggleSearchType,
  resetSearch,
  loadMore,
  goBack,
  openDetail,
  openAuthor,
  handleLike,
} = useSearchPage()
</script>

<style lang="scss" scoped>
.search-page {
  height: 100vh;
  overflow: hidden;

  &__search {
    display: block;
    width: 100%;
    min-width: 0;
  }

  &__main {
    display: flex;
    min-height: 0;
    flex-direction: column;
  }

  &__results {
    min-height: 0;
    flex: 1;
    padding: 0 var(--pm-page-gutter);
  }

  &__loading {
    display: flex;
    gap: var(--pm-space-4);
    height: 100%;
  }

  &__state {
    min-height: 520rpx;
  }

}
</style>
