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
            :placeholder="searchPlaceholder"
            @search="handleSearch"
            @clear="resetSearch"
          />
        </template>
      </pm-navbar>

      <view class="search-page__main" :style="{ height: viewportHeight }">
        <view class="search-page__tabs">
          <pm-tabs
            v-model="searchType"
            :items="searchTabs"
            @change="handleSearchTypeChange"
          />
        </view>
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
              :description="searchType === 'user'
                ? '换一个昵称或用户号再试试。'
                : '换一个关键词再试试。'"
              :show-icon="false"
            />
          </view>

          <scroll-view
            v-else-if="searchType === 'user'"
            class="search-page__users"
            scroll-y
            :show-scrollbar="false"
          >
            <text class="search-page__result-meta">{{ resultMeta }}</text>
            <view
              v-for="user in results"
              :key="user.id"
              class="search-user"
              aria-role="button"
              :aria-label="`查看${user.nickname}的主页`"
              hover-class="search-user--pressed"
              @tap="openUser(user)"
            >
              <pm-avatar
                :src="user.avatarUrl"
                :name="user.nickname"
                :size="88"
                :image-label="`${user.nickname}的头像`"
              />
              <view class="search-user__copy">
                <text class="search-user__name">{{ user.nickname }}</text>
                <text class="search-user__no">用户号 {{ user.userNo }}</text>
                <text v-if="user.bio" class="search-user__bio">{{ user.bio }}</text>
              </view>
              <pm-tag
                v-if="user.id === currentUserId"
                label="我"
                size="small"
              />
              <pm-icon
                v-else
                name="arrow-left"
                :size="22"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>
            <pm-load-more :status="loadStatus" @retry="loadMore" />
          </scroll-view>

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
  searchType,
  searchTabs,
  results,
  hasSearched,
  isLoading,
  errorMessage,
  currentUserId,
  viewportHeight,
  searchTypeLabel,
  searchPlaceholder,
  emptyTitle,
  emptyDescription,
  resultMeta,
  loadStatus,
  loadResults,
  handleSearch,
  handleSearchTypeChange,
  resetSearch,
  loadMore,
  goBack,
  openDetail,
  openAuthor,
  openUser,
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

  &__tabs {
    padding: 0 var(--pm-page-gutter);
    flex: 0 0 auto;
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

  &__users {
    height: 100%;
  }

  &__result-meta {
    display: block;
    padding: var(--pm-space-2) 0;
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }
}

.search-user {
  display: flex;
  min-height: 144rpx;
  align-items: center;
  gap: var(--pm-space-2);
  padding: var(--pm-space-3) 0;
  transition: opacity var(--pm-duration-fast) ease;

  &--pressed {
    opacity: 0.68;
  }

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 2rpx;
  }

  &__name,
  &__no,
  &__bio {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__name {
    color: var(--pm-color-text);
    font-size: 26rpx;
    font-weight: 680;
  }

  &__no,
  &__bio {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }
}
</style>
