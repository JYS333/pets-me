<template>
  <app-shell>
    <view class="pet-detail pm-page">
      <pm-navbar>
        <template #right>
          <pm-button
            icon-only
            variant="bare"
            aria-label="制作分享名片"
            @click="openShareCard"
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
        <view v-if="!pet && isLoading" class="pet-detail__state pm-container">
          <pm-skeleton width="100%" height="280" :radius="32" />
          <pm-skeleton width="60%" height="50" :radius="14" />
          <pm-skeleton width="100%" height="420" :radius="28" />
        </view>

        <view
          v-else-if="!pet && errorMessage"
          class="pet-detail__state pm-container"
        >
          <pm-empty title="个宠空间加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadPet">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="pet"
          class="pet-detail__content pm-container pm-animate-fade-in"
        >
          <text class="pm-eyebrow">A LITTLE LIFE, WELL LOVED</text>

          <view class="pet-detail__identity">
            <view class="pet-detail__identity-copy">
              <view class="pet-detail__name-row">
                <text class="pet-detail__name pm-fs-40 pm-lh-48">
                  {{ pet.name }}
                </text>
                <pm-icon
                  v-if="genderIcon"
                  class="pet-detail__gender"
                  :name="genderIcon"
                  :size="30"
                  :color="genderColor"
                  :aria-label="genderLabel"
                />
              </view>
              <text class="pet-detail__facts">
                {{ factsText }}
              </text>
              <view v-if="companionDays" class="pet-detail__companionship">
                <text>{{ isOwner ? '我们' : `和${ownerName}` }}一起生活的第</text>
                <text class="pet-detail__companion-days pm-fs-36 pm-lh-36">
                  {{ companionDays }}
                </text>
                <text>天</text>
              </view>
              <view
                v-if="pet.personality?.length"
                class="pet-detail__tags"
              >
                <pm-tag
                  v-for="tag in pet.personality"
                  :key="tag"
                  :label="`# ${tag}`"
                  tone="sage"
                  size="small"
                />
              </view>
            </view>

            <view class="pet-detail__avatar">
              <pm-image
                :src="pet.avatarUrl"
                width="100%"
                height="100%"
                :radius="28"
                :image-label="pet.name"
                transparent
              />
            </view>
          </view>

          <text
            v-if="pet.intro"
            class="pet-detail__intro pm-type-body-relaxed"
          >
            {{ pet.intro }}
          </text>

          <pet-mbti-card
            :pet-name="pet.name"
            :profile="mbtiProfile"
            :can-test="isOwner && isMbtiSupported"
            @test="openMbtiTest"
            @result="openMbtiResult"
          />

          <view class="pet-detail__wall-heading">
            <text class="pet-detail__section-title pm-type-title-relaxed">
              TA的照片墙
            </text>
            <view
              v-if="isOwner"
              class="pet-detail__wall-link"
              aria-role="button"
              aria-label="调整照片墙"
              hover-class="pet-detail__wall-link--pressed"
              @tap="openWall"
            >
              <text>调整照片墙</text>
              <pm-icon name="arrow-left" :size="22" :rotate="180" />
            </view>
          </view>

          <pet-photo-wall
            v-if="canViewWall && pet.photos?.length"
            :photos="pet.photos"
            :wall="wall"
            :image-label="pet.name"
            @preview="previewPhoto"
          />
          <pm-empty
            v-else
            compact
            title="照片墙还没有开始"
            :description="isOwner
              ? '慢慢收集，只属于它的小碎片。'
              : canViewWall
                ? '主人还没有公开照片。'
                : '主人还没有公开照片墙。'"
          >
            <view
              v-if="isOwner"
              class="pet-detail__wall-link"
              aria-role="button"
              aria-label="开始布置照片墙"
              hover-class="pet-detail__wall-link--pressed"
              @tap="openWall"
            >
              <text>开始布置</text>
              <pm-icon name="arrow-left" :size="22" :rotate="180" />
            </view>
          </pm-empty>

          <view v-if="isPopularityLoading" class="pet-detail__stats-loading">
            <pm-skeleton width="100%" height="160" :radius="32" />
          </view>

          <view v-else-if="popularityError" class="pet-detail__stats-error">
            <text>{{ popularityError }}</text>
            <pm-button
              size="small"
              variant="secondary"
              icon="retry"
              @click="loadPopularity"
            >
              重新加载
            </pm-button>
          </view>

          <template v-else-if="popularity">
            <view class="pet-detail__likes-stats" aria-label="喜爱统计">
              <view class="pet-detail__stats-item">
                <text class="pet-detail__stats-value pm-fs-64 pm-lh-64">
                  {{ popularity.like.weeklyCount }}
                </text>
                <text>本周获得喜爱数</text>
              </view>
              <view class="pet-detail__stats-item">
                <text class="pet-detail__stats-value pm-fs-64 pm-lh-64">
                  {{ popularity.like.totalCount }}
                </text>
                <text>累计获得喜爱数</text>
              </view>
              <text class="pet-detail__likes-updated">
                每周更新一次 ·
                {{ popularity.like.updatedAt
                  ? `更新于 ${formatDate(popularity.like.updatedAt, 'YYYY.MM.DD')}`
                  : '更新时间待同步' }}
              </text>
              <view
                v-if="hasWeeklyRank"
                class="pet-detail__rank-entry"
                aria-role="button"
                :aria-label="`查看上周${rankingCategoryLabel}人气榜`"
                @tap="openRanking"
              >
                <pm-icon name="vote" :size="30" color="var(--pm-color-surface)" />
                <text class="pet-detail__rank-copy">
                  上周{{ rankingCategoryLabel }}人气榜
                  <text class="pet-detail__rank-position">
                    第 {{ weeklyRank.rank }} 位
                  </text>
                </text>
                <text class="pet-detail__rank-score">
                  {{ weeklyRank.likeCount }} 次喜爱
                </text>
                <pm-icon name="arrow-left" :size="22" :rotate="180" color="var(--pm-color-surface)" />
              </view>
            </view>
          </template>

          <view v-if="isCarer" class="pet-detail__tools">
            <view class="pet-detail__tools-heading">
              <text class="pet-detail__tools-title pm-type-title-relaxed">
                照顾与记录
              </text>
              <text class="pet-detail__tools-meta">仅养护人可见</text>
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
          </view>
        </view>
        <pet-detail-footer
          v-if="pet"
          :is-owner="isOwner"
          :is-liked="isLiked"
          :is-like-submitting="isLikeSubmitting"
          @delete="openDeleteConfirm"
          @edit="openEdit"
          @like="handleLike"
        />
      </scroll-view>
      <pm-modal
        v-model="isDeleteModalVisible"
        title="删除这个个宠空间？"
        :content="deleteModalContent"
        confirm-text="确认删除"
        cancel-text="取消"
        danger
        :loading="isDeleting"
        :cancel-disabled="isDeleting"
        @confirm="confirmDelete"
      />
    </view>
  </app-shell>
</template>
<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import PetPhotoWall from '@/components/business/pet-photo-wall/index.vue'
import { formatDate } from '@/utils/format'
import PetDetailFooter from './components/PetDetailFooter.vue'
import PetMbtiCard from './components/PetMbtiCard.vue'
import { usePetDetail } from './usePetDetail'
const {
  pet, popularity, isLoading, isPopularityLoading, isLikeSubmitting,
  errorMessage, popularityError, contentHeight, isOwner, isCarer, ownerName,
  categoryLabel, rankingCategoryLabel, genderLabel, genderIcon, genderColor, ageText,
  companionDays, factsText, wall, canViewWall,
  weeklyRank, hasWeeklyRank, mbtiProfile, isMbtiSupported,
  isLiked, entries, loadPet, loadPopularity,
  isDeleteModalVisible, isDeleting, deleteModalContent,
  handleLike, previewPhoto, openWall, openRanking, openMbtiTest, openMbtiResult,
  openEntry, openShareCard,
  openEdit, openDeleteConfirm, confirmDelete,
} = usePetDetail()
</script>
<style lang="scss" scoped>
@import './index.scss';
</style>
