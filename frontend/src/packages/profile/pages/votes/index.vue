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
          <pm-page-heading
            embedded
            eyebrow="MY QUESTIONS"
            title="答案，"
            accent="一起讨论"
          />
          <text class="profile-votes__subtitle">
            我发起的提问，与认真做过的选择。
          </text>

          <view v-if="!hasAccess" class="profile-votes__state">
            <pm-empty
              title="登录后，查看你的投票"
              description="发起和参与过的投票会显示在这里。"
            >
              <template #icon>
                <pm-brand :size="34" />
              </template>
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
            title="还没有投票记录"
            description="去社区看看，或发起一个想听大家意见的问题。"
          >
            <pm-button icon="publish" @click="createVote">发起投票</pm-button>
          </pm-empty>

          <view v-else-if="hasLoaded" class="profile-votes__list">
            <profile-vote-list
              :items="votes"
              @open="openVote"
              @longpress="handleVoteLongPress"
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
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import ProfileVoteList from '@/components/business/profile-vote-list/index.vue'
import { useContentDeletion } from '@/composables/useContentDeletion'
import { useNavbar } from '@/composables/useNavbar'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useUserStore } from '@/store'
import { fetchMyVotes } from '@/service/vote'

const { isLoggedIn } = storeToRefs(useUserStore())
const { totalHeight } = useNavbar()
const hasAccess = ref(false)
const isLoading = ref(false)
const hasLoaded = ref(false)
const votes = ref([])
const errorMessage = ref('')

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)

const {
  isDeleteModalVisible,
  isDeleting,
  deleteModalTitle,
  deleteModalContent,
  handleVoteLongPress,
  shouldIgnoreTap,
  confirmDelete,
  resetDeleteState,
} = useContentDeletion({
  canDelete: () => hasAccess.value,
  removeVote(vote) {
    const index = votes.value.findIndex(item => item.id === vote.id)
    if (index >= 0) votes.value.splice(index, 1)
  },
})

async function requestAccess() {
  if (!(await requireAuthentication())) return
  hasAccess.value = true
  await loadVotes()
}

async function loadVotes(options = {}) {
  if (!hasAccess.value) return
  const { silent = false } = options
  const shouldShowLoading = !silent || !hasLoaded.value
  if (shouldShowLoading) isLoading.value = true
  errorMessage.value = ''
  try {
    votes.value = await fetchMyVotes()
    hasLoaded.value = true
  } catch {
    if (!hasLoaded.value) {
      errorMessage.value = '投票暂时没有加载出来。'
    }
  } finally {
    isLoading.value = false
  }
}

function openVote(voteItem) {
  if (shouldIgnoreTap()) return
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
  if (isLoggedIn.value && hasLoaded.value) loadVotes({ silent: true })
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
    margin-top: var(--pm-space-6);
  }
}
</style>
