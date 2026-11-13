<template>
  <app-shell>
    <view class="mine pm-page pm-tab-page">
      <pm-navbar title="我的" :show-back="false" />

      <scroll-view
        class="mine__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="mine__content pm-container pm-animate-fade-in">
          <view class="mine__intro">
            <text class="pm-eyebrow">YOUR LITTLE WORLD</text>

            <view class="mine__profile">
              <pm-avatar
                v-if="isLoggedIn"
                :src="profile?.avatarUrl"
                :name="displayName"
                :size="128"
                :image-label="`${displayName}的头像`"
              />
              <view
                v-else
                class="mine__avatar-placeholder"
                aria-hidden="true"
              >
                <pm-loading
                  v-if="authStatus === 'unknown'"
                  :size="34"
                  text=""
                />
                <pm-icon v-else name="profile" :size="52" />
              </view>

              <view class="mine__identity">
                <text class="mine__name">{{ displayName }}</text>
                <text class="mine__description">
                  {{ profileDescription }}
                </text>
              </view>

              <pm-button
                v-if="!isLoggedIn && authStatus !== 'unknown'"
                size="small"
                variant="secondary"
                @click="openLogin"
              >
                登录
              </pm-button>
            </view>

            <view class="mine__stats" aria-label="我的内容统计">
              <view
                v-for="stat in stats"
                :key="stat.label"
                class="mine__stat"
              >
                <text class="mine__stat-value">{{ stat.value }}</text>
                <text class="mine__stat-label">{{ stat.label }}</text>
              </view>
            </view>

            <view
              v-if="isLoggedIn"
              class="mine__public-link"
              aria-role="button"
              aria-label="查看我的公开主页"
              hover-class="mine__public-link--pressed"
              @tap="openPublicProfile"
            >
              <text>查看我的公开主页</text>
              <pm-icon name="arrow-left" :size="24" :rotate="180" />
            </view>
          </view>

          <view class="mine__section">
            <view class="mine__section-heading">
              <text class="mine__section-title">我的小伙伴</text>
              <text v-if="isLoggedIn" class="mine__section-meta">
                {{ pets.length }} / 3
              </text>
            </view>

            <view
              v-if="!isLoggedIn && authStatus === 'unknown'"
              class="mine__pet-loading"
            >
              <pm-skeleton width="100%" height="390" :radius="32" />
            </view>

            <view
              v-else-if="!isLoggedIn"
              class="mine__login-prompt"
            >
              <view class="mine__login-mark" aria-hidden="true">
                <pm-icon name="paw" :size="34" />
              </view>
              <view class="mine__login-copy">
                <text class="mine__login-title">把它们的小故事放在这里</text>
                <text class="mine__login-description">
                  登录后添加宠物，开始属于你们的成长记录。
                </text>
              </view>
              <pm-button size="small" @click="openLogin">
                去登录
              </pm-button>
            </view>

            <view
              v-else-if="isPetsLoading && !hasLoadedPets"
              class="mine__pet-loading"
            >
              <pm-skeleton width="100%" height="390" :radius="32" />
            </view>

            <view v-else-if="petLoadError" class="mine__pet-error">
              <view class="mine__pet-error-copy">
                <pm-icon name="alert-circle" :size="30" />
                <text>{{ petLoadError }}</text>
              </view>
              <pm-button size="small" variant="secondary" @click="loadPets">
                重新加载
              </pm-button>
            </view>

            <scroll-view
              v-else-if="pets.length"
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
                  :aria-label="`进入${pet.name}的个宠空间`"
                  hover-class="pet-card--pressed"
                  @tap="openPet(pet)"
                >
                  <view class="pet-card__image">
                    <pm-image
                      :src="pet.avatarUrl"
                      width="100%"
                      height="100%"
                      :radius="22"
                      :image-label="pet.name"
                    />
                  </view>

                  <view class="pet-card__copy">
                    <view class="pet-card__title-row">
                      <text class="pet-card__name">{{ pet.name }}</text>
                      <pm-icon
                        name="arrow-left"
                        :size="24"
                        :rotate="180"
                      />
                    </view>
                    <text class="pet-card__meta">{{ petMeta(pet) }}</text>
                    <view
                      class="pet-card__reminder"
                      :class="`pet-card__reminder--${pet.reminder?.status || 'normal'}`"
                    >
                      <pm-icon
                        :name="pet.reminder?.status === 'expired'
                          ? 'alert-circle'
                          : 'calendar'"
                        :size="24"
                      />
                      <text>
                        {{ pet.reminder?.label || '从今天起，慢慢记录' }}
                      </text>
                    </view>
                  </view>
                </view>

                <view
                  v-if="canAddPet"
                  class="pet-add-card"
                  aria-role="button"
                  aria-label="添加宠物"
                  hover-class="pet-add-card--pressed"
                  @tap="openCreatePet"
                >
                  <text class="pet-add-card__plus" aria-hidden="true">＋</text>
                  <text>添加小伙伴</text>
                </view>
              </view>
            </scroll-view>

            <pm-empty
              v-else
              compact
              title="你的小伙伴，还没登场"
              description="添加它的名字，让记录从今天开始。"
            >
              <pm-button size="small" @click="openCreatePet">
                添加第一只宠物
              </pm-button>
            </pm-empty>
          </view>

          <view class="mine__section mine__section--menu">
            <view class="mine__section-heading">
              <text class="mine__section-title">内容与设置</text>
              <text class="mine__section-meta">常用入口</text>
            </view>

            <view class="mine__menu">
              <view
                v-for="entry in accountEntries"
                :key="entry.path"
                class="mine__menu-item"
                aria-role="button"
                :aria-label="entry.label"
                hover-class="mine__menu-item--pressed"
                @tap="openEntry(entry.path)"
              >
                <view class="mine__menu-icon" aria-hidden="true">
                  <pm-icon :name="entry.icon" :size="32" />
                </view>
                <view class="mine__menu-copy">
                  <text class="mine__menu-title">{{ entry.label }}</text>
                  <text class="mine__menu-description">
                    {{ entry.description }}
                  </text>
                </view>
                <pm-icon
                  name="arrow-left"
                  :size="26"
                  :rotate="180"
                  color="var(--pm-color-text-muted)"
                />
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { useTabbar } from '@/composables/useTabbar'
import { useMinePage } from './useMinePage'

useTabbar()

const {
  profile,
  isLoggedIn,
  authStatus,
  pets,
  isPetsLoading,
  petLoadError,
  hasLoadedPets,
  contentHeight,
  displayName,
  profileDescription,
  stats,
  canAddPet,
  accountEntries,
  loadPets,
  openLogin,
  petMeta,
  openPet,
  openCreatePet,
  openEntry,
  openPublicProfile,
} = useMinePage()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
