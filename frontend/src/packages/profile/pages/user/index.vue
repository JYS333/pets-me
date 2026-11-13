<template>
  <app-shell>
    <view class="public-profile pm-page">
      <pm-navbar :title="navbarTitle">
        <template #right>
          <pm-button
            icon-only
            variant="ghost"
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
            <pm-button @click="loadProfile">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="person"
          class="public-profile__content pm-container pm-animate-fade-in"
        >
          <text class="pm-eyebrow">THE PERSON BEHIND THE PAWS</text>

          <view class="public-profile__header">
            <pm-avatar
              :src="person.avatarUrl"
              :name="person.nickname"
              :size="132"
              :image-label="`${person.nickname}的头像`"
            />
            <view class="public-profile__identity">
              <text class="public-profile__name">{{ person.nickname }}</text>
              <text class="public-profile__subtitle">
                {{ isSelf ? '我的公开主页' : '宠物主人的生活一角' }}
              </text>
            </view>
          </view>

          <text class="public-profile__bio">{{ person.bio }}</text>

          <view class="public-profile__stats">
            <text><b>{{ person.posts.length }}</b> 篇公开帖子</text>
            <text><b>{{ person.pets.length }}</b> 个小伙伴</text>
          </view>

          <view
            v-if="isSelf"
            class="public-profile__manage"
            aria-role="button"
            aria-label="管理我的内容"
            hover-class="public-profile__manage--pressed"
            @tap="openMyContent"
          >
            <text>管理我的内容</text>
            <pm-icon name="arrow-left" :size="24" :rotate="180" />
          </view>

          <view class="public-profile__section">
            <view class="public-profile__section-heading">
              <text>一起生活的小伙伴</text>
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
                    {{ speciesLabel(pet.species) }} · {{ pet.breed }}
                  </text>
                </view>
              </view>
            </scroll-view>

            <text v-else class="public-profile__empty-text">
              还没有公开展示的小伙伴。
            </text>
          </view>

          <view class="public-profile__section">
            <pm-tabs
              v-model="activeContentType"
              :items="contentTabs"
            />

            <view v-if="activeContentType === 'posts'">
              <view v-if="person.posts.length" class="profile-post-grid">
                <view
                  v-for="postItem in person.posts"
                  :key="postItem.id"
                  class="profile-post-card"
                  aria-role="button"
                  :aria-label="`查看文章：${postItem.content}`"
                  @tap="openPost(postItem)"
                >
                  <view class="profile-post-card__image">
                    <pm-image
                      :src="postItem.coverUrl"
                      width="100%"
                      height="100%"
                      :radius="24"
                      mode="aspectFill"
                      :image-label="postItem.content"
                    />
                  </view>
                  <text class="profile-post-card__content">
                    {{ postItem.content }}
                  </text>
                  <text class="profile-post-card__meta">
                    {{ formatDate(postItem.createdAt, 'MM月DD日') }}
                    · {{ formatCompactNumber(postItem.likeCount) }} 喜欢
                  </text>
                </view>
              </view>
              <pm-empty
                v-else
                compact
                title="还没有公开帖子"
                description="它的日常，还没有在这里留下痕迹。"
              />
            </view>

            <view v-else class="profile-vote-list">
              <view
                v-for="voteItem in person.votes"
                :key="voteItem.id"
                class="profile-vote-row"
                aria-role="button"
                :aria-label="`查看投票：${voteItem.vote.question}`"
                @tap="openVote(voteItem)"
              >
                <text class="profile-vote-row__question">
                  {{ voteItem.vote.question }}
                </text>
                <view class="profile-vote-row__meta">
                  <text>{{ voteItem.vote.totalVotes }} 人参与</text>
                  <text>{{ voteItem.vote.options.length }} 个选项</text>
                  <pm-icon name="arrow-left" :size="22" :rotate="180" />
                </view>
              </view>
              <pm-empty
                v-if="!person.votes.length"
                compact
                title="还没有公开投票"
                description="发起的提问会出现在这里。"
              />
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { usePublicProfilePage } from './usePublicProfilePage'

const {
  person,
  isLoading,
  errorMessage,
  activeContentType,
  contentHeight,
  navbarTitle,
  isSelf,
  contentTabs,
  loadProfile,
  speciesLabel,
  openPet,
  openPost,
  openVote,
  openMyContent,
  formatCompactNumber,
  formatDate,
} = usePublicProfilePage()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
