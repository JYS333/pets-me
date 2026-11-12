<template>
  <app-shell>
    <view class="profile-posts pm-page">
      <pm-navbar title="我的帖子" />

      <view class="profile-posts__content pm-container">
        <pm-empty
          v-if="!hasAccess"
          title="登录后查看我的帖子"
          description="你的发布记录会显示在这里。"
        >
          <pm-button @click="requestAccess">登录</pm-button>
        </pm-empty>

        <view v-else-if="isLoading" class="profile-posts__loading">
          <pm-skeleton width="100%" height="180" :radius="24" />
          <pm-skeleton width="100%" height="180" :radius="24" />
        </view>

        <pm-empty
          v-else-if="!posts.length"
          title="还没有发布帖子"
          description="去社区分享第一段宠物日常吧。"
        />

        <view v-else class="profile-posts__list">
          <view
            v-for="post in posts"
            :key="post.id"
            class="post-row"
            @tap="openPost(post)"
          >
            <pm-image
              :src="post.coverUrl"
              width="164rpx"
              height="164rpx"
              :radius="20"
              :image-label="post.content"
            />
            <view class="post-row__copy">
              <text class="post-row__content">{{ post.content }}</text>
              <view class="post-row__meta">
                <pm-tag
                  :label="statusLabel(post.reviewStatus)"
                  :tone="post.reviewStatus === 'published' ? 'success' : 'primary'"
                  size="small"
                />
                <text>{{ formatDate(post.createdAt, 'MM.DD HH:mm') }}</text>
              </view>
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
import { fetchMyPosts } from '@/service/community'
import { formatDate } from '@/utils/format'

const hasAccess = ref(false)
const isLoading = ref(true)
const posts = ref([])

const statusLabels = {
  reviewing: '审核中',
  published: '已发布',
  rejected: '未通过',
  removed: '已下架',
}

function statusLabel(status) {
  return statusLabels[status] || '已发布'
}

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  loadPosts()
}

async function loadPosts() {
  isLoading.value = true
  try {
    posts.value = await fetchMyPosts()
  } catch (error) {
    uni.$showToast(error?.message || '帖子加载失败')
  } finally {
    isLoading.value = false
  }
}

function openPost(post) {
  uni.$router.navigateTo({
    url: `/packages/community/pages/post-detail/index?postId=${post.id}`,
  })
}

requestAccess()
</script>

<style lang="scss" scoped>
.profile-posts {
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

.post-row {
  display: flex;
  gap: var(--pm-space-4);
  padding: var(--pm-space-3);
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &__copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    justify-content: space-between;
    padding: var(--pm-space-2) 0;
  }

  &__content {
    display: -webkit-box;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: 27rpx;
    line-height: 1.55;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  &__meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }
}
</style>
