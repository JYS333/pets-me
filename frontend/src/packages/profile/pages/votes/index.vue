<template>
  <app-shell>
    <view class="profile-votes pm-page">
      <pm-navbar title="我的投票" />

      <scroll-view
        class="profile-votes__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="profile-votes__content pm-container pm-animate-fade-in">
          <text class="pm-eyebrow">MY QUESTIONS</text>
          <text class="profile-votes__title">和大家一起找答案</text>
          <text class="profile-votes__subtitle">
            我发起的提问，与认真做过的选择。
          </text>

          <view v-if="!hasAccess" class="profile-votes__state">
            <pm-empty
              title="登录后，查看你的投票"
              description="发起和参与过的投票会显示在这里。"
            >
              <pm-button @click="requestAccess">登录后查看</pm-button>
            </pm-empty>
          </view>

          <view v-else-if="isLoading" class="profile-votes__loading">
            <pm-skeleton width="100%" height="200" :radius="24" />
            <pm-skeleton width="100%" height="200" :radius="24" />
          </view>

          <view v-else-if="errorMessage" class="profile-votes__state">
            <pm-empty title="投票加载失败" :description="errorMessage">
              <pm-button @click="loadVotes">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!votes.length"
            title="还没有投票记录"
            description="去社区看看，或发起一个想听大家意见的问题。"
          >
            <pm-button @click="createVote">发起投票</pm-button>
          </pm-empty>

          <view v-else class="profile-votes__list">
            <view
              v-for="voteItem in votes"
              :key="voteItem.id"
              class="my-vote"
              aria-role="button"
              :aria-label="`查看投票：${voteItem.vote.question}`"
              @tap="openVote(voteItem)"
            >
              <view class="my-vote__head">
                <pm-tag
                  :label="voteItem.vote.hasVoted ? '已参与' : '我发起的'"
                  :tone="voteItem.vote.hasVoted ? 'sage' : 'primary'"
                  size="small"
                />
                <text>{{ voteItem.vote.totalVotes }} 人参与</text>
              </view>
              <text class="my-vote__question">
                {{ voteItem.vote.question }}
              </text>
              <view class="my-vote__footer">
                <text>{{ voteItem.vote.options.length }} 个选项</text>
                <text>{{ deadlineLabel(voteItem.vote.endsAt) }}</text>
                <pm-icon name="arrow-left" :size="22" :rotate="180" />
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchMyVotes } from '@/service/vote'
import { formatDate } from '@/utils/format'

const { isLoggedIn } = storeToRefs(useUserStore())
const { totalHeight } = useNavbar()
const hasAccess = ref(false)
const isLoading = ref(false)
const hasLoaded = ref(false)
const votes = ref([])
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  await loadVotes()
}

async function loadVotes() {
  if (!hasAccess.value) return
  isLoading.value = true
  errorMessage.value = ''
  try {
    votes.value = await fetchMyVotes()
    hasLoaded.value = true
  } catch {
    errorMessage.value = '投票暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

function deadlineLabel(endsAt) {
  const timestamp = new Date(endsAt).getTime()
  if (!Number.isFinite(timestamp) || timestamp <= Date.now()) {
    return '已截止'
  }
  return `${formatDate(endsAt, 'MM.DD HH:mm')} 截止`
}

function openVote(voteItem) {
  uni.$router.navigateTo({
    url: `/packages/community/pages/vote-detail/index?voteId=${voteItem.id}`,
  })
}

function createVote() {
  uni.$router.navigateTo({
    url: '/packages/compose/pages/vote/index',
  })
}

watch(
  isLoggedIn,
  async loggedIn => {
    hasAccess.value = loggedIn
    if (loggedIn && !hasLoaded.value) await loadVotes()
    if (!loggedIn) {
      votes.value = []
      hasLoaded.value = false
    }
  },
  { immediate: true },
)

onShow(() => {
  if (isLoggedIn.value && hasLoaded.value) loadVotes()
})
</script>

<style lang="scss" scoped>
.profile-votes {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: var(--pm-space-8);
  }

  &__title {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 46rpx;
    font-weight: 720;
  }

  &__subtitle {
    display: block;
    margin-top: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__state {
    margin-top: var(--pm-space-5);
  }

  &__loading,
  &__list {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-6);
  }
}

.my-vote {
  padding: var(--pm-space-4);
  background: var(--pm-color-surface);
  border-radius: var(--pm-radius-md);

  &__head,
  &__footer {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__head {
    justify-content: space-between;
  }

  &__question {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 29rpx;
    font-weight: 650;
    line-height: 1.55;
  }

  &__footer {
    margin-top: var(--pm-space-3);

    pm-icon {
      margin-left: auto;
    }
  }
}
</style>
