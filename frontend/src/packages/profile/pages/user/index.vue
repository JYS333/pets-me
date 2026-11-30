<template>
  <app-shell>
    <view class="public-profile pm-page">
      <pm-navbar :title="navbarTitle">
        <template #right>
          <pm-button
            v-if="isShareEnabled"
            icon-only
            variant="bare"
            aria-label="分享个人主页"
            open-type="share"
          >
            <pm-icon name="share" :size="32" />
          </pm-button>
        </template>
      </pm-navbar>

      <scroll-view
        class="public-profile__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="public-profile__state pm-container">
          <pm-skeleton width="128rpx" height="128" :radius="64" />
          <pm-skeleton width="52%" height="48" :radius="14" />
          <pm-skeleton width="100%" height="120" :radius="24" />
        </view>

        <view
          v-else-if="errorMessage"
          class="public-profile__state pm-container"
        >
          <pm-empty title="个人主页加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadProfile">
              重新加载
            </pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="person"
          class="public-profile__content pm-container"
        >
          <text class="pm-eyebrow">THE PERSON BEHIND THE PAWS</text>

          <view class="public-profile__header">
            <view
              class="public-profile__avatar-entry"
              :aria-role="isSelf ? 'button' : undefined"
              :aria-label="isSelf ? '编辑个人资料' : ''"
              :hover-class="
                isSelf ? 'public-profile__avatar-entry--pressed' : 'none'
              "
              @tap="openProfileEdit"
            >
              <pm-avatar
                :src="person.avatarUrl"
                :name="person.nickname"
                :size="132"
                :image-label="`${person.nickname}的头像`"
              />
              <view
                v-if="isSelf"
                class="public-profile__avatar-edit"
                aria-hidden="true"
              >
                <pm-icon name="edit" :size="16" />
              </view>
            </view>
            <view class="public-profile__identity">
              <view class="public-profile__name-row">
                <text class="public-profile__name pm-type-subheading">
                  {{ person.nickname }}
                </text>
                <pm-icon
                  v-if="genderIcon"
                  class="public-profile__gender"
                  :name="genderIcon"
                  :size="30"
                  :color="genderColor"
                  :aria-label="genderLabel"
                />
              </view>
              <text v-if="person.userNo" class="public-profile__user-no">
                用户号 {{ person.userNo }}
              </text>
            </view>
            <user-follow-action
              :person="person"
              :is-self="isSelf"
            />
          </view>

          <view class="public-profile__stats" aria-label="个人主页统计">
            <view
              v-for="stat in stats"
              :key="stat.label"
              class="public-profile__stat"
            >
              <text class="public-profile__stat-value">{{ stat.value }}</text>
              <text class="public-profile__stat-label">{{ stat.label }}</text>
            </view>
          </view>

          <text class="public-profile__bio pm-type-body-relaxed">
            {{ person.bio }}
          </text>

          <view class="public-profile__section">
            <view class="public-profile__section-heading">
              <text>一起生活的小宠</text>
              <text>{{ person.pets.length }} 位</text>
            </view>

            <scroll-view
              v-if="person.pets.length"
              class="public-profile__pets"
              scroll-x
              :show-scrollbar="false"
            >
              <view class="public-profile__pets-track">
                <view
                  v-for="pet in person.pets"
                  :key="pet.id"
                  class="public-pet-card"
                  aria-role="button"
                  :aria-label="`进入${pet.name}的个宠空间`"
                  @tap="openPet(pet)"
                >
                  <view class="public-pet-card__image">
                    <pm-image
                      :src="pet.avatarUrl"
                      width="100%"
                      height="100%"
                      :radius="28"
                      :image-label="pet.name"
                    />
                  </view>
                  <text class="public-pet-card__name">{{ pet.name }}</text>
                  <text class="public-pet-card__meta">
                    {{ pet.category?.name || '分类待补充' }}
                  </text>
                </view>
              </view>
            </scroll-view>

            <text v-else class="public-profile__empty-text">
              还没有公开展示的小伙伴。
            </text>
          </view>

          <view class="public-profile__content-section">
            <view v-if="isSelf" class="public-profile__content-heading">
              <text class="pm-type-title-relaxed">公开内容</text>
              <pm-button
                icon-only
                variant="bare"
                aria-label="了解公开内容范围"
                @click="isContentInfoVisible = true"
              >
                <pm-icon name="alert-circle" :size="30" />
              </pm-button>
            </view>
            <view class="public-profile__tabs">
              <pm-tabs
                v-model="activeContentType"
                :items="contentTabs"
              />
            </view>

            <view v-if="activeContentType === 'posts'">
              <profile-post-grid
                v-if="person.posts.length"
                :items="person.posts"
                @open="openPost"
                @longpress="handlePostLongPress"
              />
              <pm-empty
                v-else
                compact
                title="还没有公开帖子"
                description="它的日常，还没有在这里留下痕迹。"
              />
            </view>

            <view v-else class="profile-vote-list">
              <profile-vote-list
                v-if="person.votes.length"
                :items="person.votes"
                @open="openVote"
                @longpress="handleVoteLongPress"
              />
              <pm-empty
                v-if="!person.votes.length"
                compact
                title="还没有公开投票"
                description="发起的提问会出现在这里。"
              />
            </view>
          </view>
        </view>
        <pm-footer v-if="person && coCarePetId && !isSelf">
          <pm-button
            block
            icon="profile"
            :disabled="!canBindCoCare"
            @click="openBindConfirm"
          >
            {{ bindButtonLabel }}
          </pm-button>
        </pm-footer>
      </scroll-view>

      <pm-modal
        v-model="isBindModalVisible"
        title="一起照顾它？"
        :content="bindModalContent"
        confirm-text="确认绑定"
        cancel-text="再看看"
        :loading="isBinding"
        :confirm-disabled="!canBindCoCare"
        @confirm="confirmBind"
      />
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
      <pm-modal
        v-if="isSelf"
        v-model="isContentInfoVisible"
        title="公开内容说明"
        content="这里仅展示审核通过并已发布的内容。待审核和已驳回的内容不会出现在个人主页，可在“我的帖子 / 我的投票”中查看原因、修改并重新提交。"
        confirm-text="知道了"
        :show-cancel="false"
        @confirm="isContentInfoVisible = false"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import ProfilePostGrid from '@/components/business/profile-post-grid/index.vue'
import ProfileVoteList from '@/components/business/profile-vote-list/index.vue'
import UserFollowAction from '@/components/business/user-follow-action/index.vue'
import { usePublicProfilePage } from './usePublicProfilePage'

const isContentInfoVisible = ref(false)

const {
  person,
  isSelf,
  isShareEnabled,
  isLoading,
  errorMessage,
  activeContentType,
  coCarePetId,
  canBindCoCare,
  bindButtonLabel,
  bindModalContent,
  isBindModalVisible,
  isBinding,
  contentHeight,
  navbarTitle,
  stats,
  genderIcon,
  genderColor,
  genderLabel,
  contentTabs,
  deleteModalTitle,
  deleteModalContent,
  isDeleteModalVisible,
  isDeleting,
  loadProfile,
  openProfileEdit,
  openBindConfirm,
  confirmBind,
  openPet,
  openPost,
  openVote,
  handlePostLongPress,
  handleVoteLongPress,
  confirmDelete,
  resetDeleteState,
} = usePublicProfilePage()
</script>
<style lang="scss" scoped>
@import './index.scss';
</style>
