<template>
  <app-shell>
    <view class="profile-following pm-page">
      <pm-navbar title="我的关注">
        <template #right>
          <profile-nav-summary
            v-if="hasAccess"
            :items="[{ label: '关注', value: String(total) }]"
            :label="`已关注 ${total} 人`"
          />
        </template>
      </pm-navbar>

      <scroll-view
        class="profile-following__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
        @scrolltolower="loadMore"
      >
        <view class="profile-following__content pm-container">
          <pm-page-heading
            embedded
            eyebrow="PEOPLE I FOLLOWED"
            title="关注的人，"
            accent="都在这里"
          />

          <view v-if="!hasAccess" class="profile-following__state">
            <pm-empty
              title="登录后，查看你的关注"
              description="你关注的人会集中显示在这里。"
            >
              <pm-button @click="requestAccess">登录后查看</pm-button>
            </pm-empty>
          </view>

          <view
            v-else-if="!hasLoaded && isLoading"
            class="profile-following__loading"
          >
            <pm-skeleton width="100%" height="128" :radius="24" />
            <pm-skeleton width="100%" height="128" :radius="24" />
          </view>

          <view
            v-else-if="!hasLoaded && errorMessage"
            class="profile-following__state"
          >
            <pm-empty
              title="关注列表加载失败"
              :description="errorMessage"
            >
              <pm-button icon="retry" @click="loadFollowing({ reset: true })">
                重新加载
              </pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="hasLoaded && !users.length"
            title="还没有关注任何人"
            description="在他人公开主页点击关注，就会出现在这里。"
          />

          <view v-else-if="hasLoaded" class="profile-following__list">
            <view
              v-for="user in users"
              :key="user.id"
              class="profile-following__item"
              aria-role="button"
              :aria-label="`查看${user.nickname}的主页`"
              hover-class="profile-following__item--pressed"
              @tap="openUser(user)"
            >
              <pm-avatar
                :src="user.avatarUrl"
                :name="user.nickname"
                :size="96"
                :image-label="`${user.nickname}的头像`"
              />
              <view class="profile-following__copy">
                <text class="profile-following__name">
                  {{ user.nickname }}
                </text>
                <text class="profile-following__meta">
                  用户号 {{ user.userNo || '待补充' }}
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="20"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <pm-load-more
              :status="loadStatus"
              @retry="retryLoadMore"
            />
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ProfileNavSummary from '@/components/business/profile-nav-summary/index.vue'
import { useFollowingPage } from './useFollowingPage'

const {
  users,
  hasAccess,
  isLoading,
  hasLoaded,
  total,
  errorMessage,
  loadStatus,
  contentHeight,
  requestAccess,
  loadFollowing,
  loadMore,
  retryLoadMore,
  openUser,
} = useFollowingPage()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
