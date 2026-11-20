<template>
  <app-shell>
    <view class="mine pm-page">
      <pm-page-loading :visible="isPageLoading" />

      <scroll-view
        v-if="!isPageLoading"
        class="mine__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view
          class="mine__content pm-container pm-animate-fade-in"
          :style="{ paddingTop: contentTopInset }"
        >
          <view class="mine__intro">
            <view class="mine__profile">
              <view
                v-if="isLoggedIn"
                class="mine__avatar-entry"
                aria-role="button"
                aria-label="编辑个人资料"
                hover-class="mine__avatar-entry--pressed"
                @tap="openProfileEdit"
              >
                <pm-avatar
                  :src="profile?.avatarUrl"
                  :name="displayName"
                  :size="96"
                  :image-label="`${displayName}的头像`"
                />
                <view class="mine__avatar-edit" aria-hidden="true">
                  <pm-icon name="edit" :size="16" />
                </view>
              </view>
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
                <view
                  v-if="isLoggedIn"
                  class="mine__identity-entry"
                  aria-role="button"
                  aria-label="查看我的公开主页"
                  hover-class="mine__identity-entry--pressed"
                  @tap="openPublicProfile"
                >
                  <view class="mine__name-row">
                    <text class="mine__name">{{ displayName }}</text>
                    <pm-icon
                      v-if="profileGenderIcon"
                      class="mine__gender"
                      :name="profileGenderIcon"
                      :size="26"
                      :color="profileGenderColor"
                      :aria-label="profileGenderLabel"
                    />
                  </view>
                </view>
                <text v-else class="mine__name">{{ displayName }}</text>
              </view>

              <view
                v-if="!isLoggedIn && authStatus !== 'unknown'"
                class="mine__login-link pm-inline-text pm-inline-text--sm"
                aria-role="button"
                aria-label="登录"
                hover-class="mine__login-link--pressed"
                @tap="openLogin"
              >
                <text>登录</text>
                <pm-icon name="arrow-left" :size="20" :rotate="180" />
              </view>
              <view
                v-else-if="isLoggedIn"
                class="mine__profile-link pm-inline-text pm-inline-text--sm"
                aria-role="button"
                aria-label="查看我的公开主页"
                hover-class="mine__profile-link--pressed"
                @tap="openPublicProfile"
              >
                <text>主页</text>
                <pm-icon name="arrow-left" :size="20" :rotate="180" />
              </view>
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
          </view>

          <pet-partner-section
            :is-logged-in="isLoggedIn"
            :auth-status="authStatus"
            :pets="pets"
            :is-loading="isPetsLoading"
            :has-loaded="hasLoadedPets"
            :error-message="petLoadError"
            :can-add="canAddPet"
            @login="openLogin"
            @reload="loadPets"
            @open="openPet"
            @create="openCreatePet"
          />

          <view class="mine__section mine__section--menu">
            <view class="mine__section-heading">
              <text class="mine__section-title pm-type-title-relaxed">
                内容与设置
              </text>
            </view>

            <view class="mine__menu">
              <view
                v-for="entry in accountEntries"
                :key="entry.path"
                class="mine__menu-item"
                aria-role="button"
                :aria-label="entry.label"
                hover-class="mine__menu-item--pressed"
                @tap="openEntry(entry)"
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
                  :size="20"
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
import PetPartnerSection from './components/PetPartnerSection.vue'
import { useMinePage } from './useMinePage'

useTabbar()

const {
  profile,
  isLoggedIn,
  authStatus,
  isPageLoading,
  pets,
  isPetsLoading,
  petLoadError,
  hasLoadedPets,
  contentHeight,
  contentTopInset,
  displayName,
  profileGenderIcon,
  profileGenderColor,
  profileGenderLabel,
  stats,
  canAddPet,
  accountEntries,
  loadPets,
  openLogin,
  openPet,
  openCreatePet,
  openProfileEdit,
  openEntry,
  openPublicProfile,
} = useMinePage()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
