<template>
  <app-shell>
    <view class="mine pm-page">
      <scroll-view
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
                  :size="128"
                  :image-label="`${displayName}的头像`"
                />
                <view class="mine__avatar-edit" aria-hidden="true">
                  <pm-icon name="edit" :size="20" />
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
                <text class="mine__name">{{ displayName }}</text>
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
                <pm-icon name="arrow-left" :size="24" :rotate="180" />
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
                <pm-icon name="arrow-left" :size="24" :rotate="180" />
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

          <view class="mine__section">
            <view class="mine__section-heading">
              <text class="mine__section-title">我的小宠</text>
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
              aria-role="button"
              aria-label="登录后添加宠物"
              hover-class="mine__login-prompt--pressed"
              @tap="openLogin"
            >
              <view class="mine__login-mark" aria-hidden="true">
                <pm-icon name="paw" :size="34" />
              </view>
              <view class="mine__login-copy">
                <text class="mine__login-title">把小伙伴放到这里</text>
                <text class="mine__login-description">
                  登录后即可添加和记录
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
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
                  :class="`pet-card--${pet.gender || 'unknown'}`"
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
                      :radius="24"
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
                    <view
                      class="pet-card__meta pm-inline-text pm-inline-text--sm"
                    >
                      <text>{{ petAge(pet) }}</text>
                      <pm-icon
                        :name="petGenderIcon(pet.gender)"
                        :size="24"
                        :color="petGenderColor(pet.gender)"
                        :aria-label="petGenderLabel(pet.gender)"
                      />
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
  contentTopInset,
  displayName,
  stats,
  canAddPet,
  accountEntries,
  loadPets,
  openLogin,
  petAge,
  petGenderIcon,
  petGenderColor,
  petGenderLabel,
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
