<template>
  <app-shell>
    <view class="pet-detail pm-page">
      <pm-navbar :title="pet?.name || '个宠空间'">
        <template #right>
          <pm-button
            icon-only
            variant="ghost"
            aria-label="分享个宠空间"
            open-type="share"
          >
            <pm-icon name="share" :size="32" />
          </pm-button>
        </template>
      </pm-navbar>

      <scroll-view
        class="pet-detail__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="pet-detail__state pm-container">
          <pm-skeleton width="100%" height="280" :radius="32" />
          <pm-skeleton width="60%" height="50" :radius="14" />
          <pm-skeleton width="100%" height="420" :radius="28" />
        </view>

        <view
          v-else-if="errorMessage"
          class="pet-detail__state pm-container"
        >
          <pm-empty title="个宠空间加载失败" :description="errorMessage">
            <pm-button @click="loadPet">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="pet"
          class="pet-detail__content pm-container pm-animate-fade-in"
        >
          <text class="pm-eyebrow">A LITTLE LIFE, WELL LOVED</text>

          <view
            class="pet-detail__owner"
            aria-role="button"
            :aria-label="`查看${ownerName}的个人主页`"
            @tap="openOwnerProfile"
          >
            <pm-avatar
              :src="pet.owner?.avatarUrl"
              :name="ownerName"
              :size="40"
            />
            <text>{{ ownerName }} 的小伙伴</text>
            <pm-icon name="arrow-left" :size="20" :rotate="180" />
          </view>

          <view class="pet-detail__identity">
            <view class="pet-detail__identity-copy">
              <text class="pet-detail__name">{{ pet.name }}</text>
              <text class="pet-detail__facts">
                {{ speciesLabel }} · {{ genderLabel }} · {{ ageText }}
              </text>
              <text class="pet-detail__breed">{{ pet.breed }}</text>
            </view>

            <view class="pet-detail__avatar">
              <pm-image
                :src="pet.avatarUrl"
                width="100%"
                height="100%"
                :radius="28"
                :image-label="pet.name"
                :retryable="true"
              />
            </view>
          </view>

          <view class="pet-detail__tags">
            <pm-tag
              v-for="tag in pet.personality || []"
              :key="tag"
              :label="`# ${tag}`"
              tone="sage"
              size="small"
            />
            <pm-tag
              v-if="pet.mbti"
              :label="pet.mbti"
              tone="primary"
              size="small"
            />
          </view>

          <text v-if="pet.intro" class="pet-detail__intro">
            {{ pet.intro }}
          </text>
          <text v-if="pet.mbti" class="pet-detail__mbti-note">
            MBTI 由主人填写，仅作趣味标签。
          </text>

          <view
            v-if="isOwner && pet.reminder?.nextCareDate"
            class="pet-detail__reminder"
            :class="`pet-detail__reminder--${pet.reminder.status}`"
          >
            <pm-icon
              :name="pet.reminder.status === 'expired' ? 'alert-circle' : 'calendar'"
              :size="28"
            />
            <view>
              <text class="pet-detail__reminder-title">健康提醒</text>
              <text class="pet-detail__reminder-text">
                {{ pet.reminder.label }} · 仅自己可见
              </text>
            </view>
          </view>

          <view class="pet-detail__wall-heading">
            <view>
              <text class="pet-detail__section-title">它的小世界</text>
              <text v-if="wallPhotos.length" class="pet-detail__section-meta">
                {{ wallPhotos.length }} 张照片
              </text>
            </view>
            <pm-button
              v-if="isOwner"
              size="small"
              variant="ghost"
              @click="openWall"
            >
              整理照片
            </pm-button>
          </view>

          <pet-photo-wall
            v-if="wallPhotos.length"
            :photos="wallPhotos"
            :cover-id="coverPhotoId"
            :image-label="pet.name"
            @preview="previewPhoto"
          />
          <pm-empty
            v-else
            compact
            title="照片墙还没有开始"
            :description="isOwner
              ? '慢慢收集，只属于它的小碎片。'
              : '主人还没有公开照片。'"
          >
            <pm-button v-if="isOwner" size="small" @click="openWall">
              添加照片
            </pm-button>
          </pm-empty>

          <text class="pet-detail__wall-note">
            没有特别的日子，也有值得留下的瞬间。
          </text>

          <view v-if="isOwner" class="pet-detail__tools">
            <view class="pet-detail__tools-heading">
              <text>照顾与记录</text>
              <text>仅自己可见</text>
            </view>

            <view
              v-for="entry in entries"
              :key="entry.label"
              class="pet-tool-row"
              aria-role="button"
              :aria-label="entry.label"
              hover-class="pet-tool-row--pressed"
              @tap="openEntry(entry.path)"
            >
              <view class="pet-tool-row__icon" aria-hidden="true">
                <pm-icon :name="entry.icon" :size="30" />
              </view>
              <view class="pet-tool-row__copy">
                <text class="pet-tool-row__title">{{ entry.label }}</text>
                <text class="pet-tool-row__description">
                  {{ entry.description }}
                </text>
              </view>
              <pm-icon
                name="arrow-left"
                :size="24"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <pm-button
              class="pet-detail__share-card-button"
              variant="secondary"
              block
              @click="openShareCard"
            >
              制作分享名片
            </pm-button>
          </view>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import PetPhotoWall from '@/components/business/pet-photo-wall/index.vue'
import { usePetDetail } from './usePetDetail'

const {
  pet,
  isLoading,
  errorMessage,
  contentHeight,
  isOwner,
  ownerName,
  speciesLabel,
  genderLabel,
  ageText,
  wallPhotos,
  coverPhotoId,
  entries,
  loadPet,
  previewPhoto,
  openOwnerProfile,
  openWall,
  openEntry,
  openShareCard,
} = usePetDetail()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
