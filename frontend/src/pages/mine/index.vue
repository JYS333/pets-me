<template>
  <app-shell>
    <view class="mine pm-page pm-tab-page">
      <pm-navbar title="我的" :show-back="false" />

      <view class="mine__content pm-container">
        <view class="mine__profile">
          <pm-avatar
            :name="displayName"
            :size="112"
            :bordered="true"
          />
          <view class="mine__identity">
            <view class="mine__name-row">
              <text class="mine__name">{{ displayName }}</text>
              <pm-tag
                :label="identityLabel"
                :tone="isLoggedIn ? 'success' : 'neutral'"
                size="small"
              />
            </view>
            <text class="mine__description">
              {{ isLoggedIn ? '记录宠物成长，也分享每一次陪伴。' : '登录后可以记录宠物成长和参与社区互动。' }}
            </text>
          </view>
          <pm-button
            v-if="authStatus === 'guest'"
            size="small"
            variant="outline"
            @click="openLogin"
          >
            登录
          </pm-button>
        </view>

        <view class="mine__stats">
          <view class="mine__stat">
            <text class="mine__stat-value pm-font-gothic-bold">{{ profile?.stats?.postCount || 0 }}</text>
            <text class="mine__stat-label">动态</text>
          </view>
          <view class="mine__stat">
            <text class="mine__stat-value pm-font-gothic-bold">{{ profile?.stats?.likeCount || 0 }}</text>
            <text class="mine__stat-label">获赞</text>
          </view>
          <view class="mine__stat">
            <text class="mine__stat-value pm-font-gothic-bold">{{ profile?.stats?.createdVoteCount || 0 }}</text>
            <text class="mine__stat-label">投票</text>
          </view>
        </view>

        <view class="mine__section">
          <view class="mine__section-heading">
            <text class="mine__section-title">我的宠物</text>
            <pm-tag label="最多 3 只" variant="outline" size="small" />
          </view>
          <scroll-view
            v-if="pets.length"
            class="mine__pets"
            scroll-x
            :show-scrollbar="false"
          >
            <view class="mine__pets-track">
              <view
                v-for="pet in pets"
                :key="pet.id"
                class="pet-card"
                aria-role="button"
                :aria-label="`查看${pet.name}的主页`"
                @tap="openPet(pet)"
              >
                <view class="pet-card__image">
                  <pm-image
                    :src="pet.avatarUrl"
                    width="100%"
                    height="100%"
                    :radius="0"
                    :image-label="pet.name"
                  />
                </view>
                <view class="pet-card__copy">
                  <view class="pet-card__title-row">
                    <text class="pet-card__name">{{ pet.name }}</text>
                    <pm-tag
                      :label="genderLabel(pet.gender)"
                      variant="outline"
                      size="small"
                    />
                  </view>
                  <text class="pet-card__breed">{{ pet.breed }}</text>
                  <text
                    class="pet-card__reminder"
                    :class="`pet-card__reminder--${pet.reminder?.status}`"
                  >
                    {{ pet.reminder?.label }}
                  </text>
                </view>
              </view>

              <view
                v-if="pets.length < 3"
                class="pet-add-card"
                aria-role="button"
                aria-label="添加宠物"
                @tap="openCreatePet"
              >
                <view class="pet-add-card__plus" aria-hidden="true">+</view>
                <text>添加宠物</text>
              </view>
            </view>
          </scroll-view>

          <pm-empty
            v-else
            compact
            title="还没有宠物"
            description="添加第一只宠物，开始记录它的成长。"
          >
            <pm-button size="small" @click="openCreatePet">
              添加宠物
            </pm-button>
          </pm-empty>
        </view>

        <view class="mine__menu">
          <view
            v-for="entry in accountEntries"
            :key="entry.path"
            class="mine__menu-item"
            @tap="openEntry(entry.path)"
          >
            <text>{{ entry.label }}</text>
            <text class="mine__menu-arrow">›</text>
          </view>
        </view>
      </view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useTabbar } from '@/composables/useTabbar'
import { useUserStore } from '@/store'
import { fetchPets } from '@/service/pet'

useTabbar()

const userStore = useUserStore()
const {
  authStatus,
  isLoggedIn,
  profile,
} = storeToRefs(userStore)
const pets = ref([])
const accountEntries = [
  {
    label: '我的帖子',
    path: '/packages/profile/pages/posts/index',
  },
  {
    label: '我的投票',
    path: '/packages/profile/pages/votes/index',
  },
  {
    label: '消息',
    path: '/packages/message/pages/index/index',
  },
  {
    label: '设置',
    path: '/packages/profile/pages/settings/index',
  },
]

const displayName = computed(
  () => profile.value?.nickname || 'pets-me新用户',
)
const identityLabel = computed(() => {
  if (authStatus.value === 'authenticated') return '已登录'
  if (authStatus.value === 'unknown') return '会话检查中'
  return '游客'
})

function openLogin() {
  userStore.openLogin()
}

function genderLabel(gender) {
  if (gender === 'male') return '男孩'
  if (gender === 'female') return '女孩'
  return '未知'
}

function openPet(pet) {
  uni.$router.navigateTo({
    url: `/packages/pet/pages/detail/index?petId=${pet.id}`,
  })
}

async function openCreatePet() {
  if (!(await userStore.waitForAuthentication())) return
  uni.$router.navigateTo({
    url: '/packages/pet/pages/edit/index',
  })
}

function openEntry(path) {
  uni.$router.navigateTo({ url: path })
}

onShow(async () => {
  try {
    pets.value = await fetchPets()
  } catch (error) {
    uni.$showToast(error?.message || '宠物列表加载失败')
  }
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
