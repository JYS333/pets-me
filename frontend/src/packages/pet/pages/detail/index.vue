<template>
  <app-shell>
    <view class="pet-detail pm-page">
      <pm-navbar :title="pet?.name || '个宠空间'">
        <template #right>
          <pm-button
            icon-only
            variant="bare"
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

          <text v-if="pet.intro" class="pet-detail__intro">
            {{ pet.intro }}
          </text>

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

          <view v-if="companionDays" class="pet-detail__companionship">
            <text>{{ isOwner ? '我们' : `和${ownerName}` }}一起生活的第</text>
            <text class="pet-detail__companion-days">{{ companionDays }}</text>
            <text>天</text>
          </view>

          <view v-if="isPopularityLoading" class="pet-detail__stats-loading">
            <pm-skeleton width="100%" height="160" :radius="32" />
          </view>

          <view v-else-if="popularityError" class="pet-detail__stats-error">
            <text>{{ popularityError }}</text>
            <pm-button size="small" variant="secondary" @click="loadPopularity">
              重新加载
            </pm-button>
          </view>

          <template v-else-if="popularity">
            <view class="pet-detail__likes-stats" aria-label="获赞统计">
              <view>
                <text class="pet-detail__stats-value">
                  {{ popularity.like.weeklyCount }}
                </text>
                <text>本周统计</text>
              </view>
              <view>
                <text class="pet-detail__stats-value">
                  {{ popularity.like.totalCount }}
                </text>
                <text>累计获赞</text>
              </view>
              <text class="pet-detail__likes-updated">
                每周更新一次 · 更新于
                {{ formatDate(popularity.like.updatedAt, 'YYYY.MM.DD') }}
              </text>
            </view>

            <view
              v-if="hasWeeklyRank"
              class="pet-detail__rank-entry"
              aria-role="button"
              :aria-label="`查看上周${speciesLabel}人气榜`"
              @tap="openRanking"
            >
              <pm-icon name="vote" :size="30" />
              <text class="pet-detail__rank-copy">
                上周{{ speciesLabel }}人气榜
                <text class="pet-detail__rank-position">
                  第 {{ weeklyRank.rank }} 位
                </text>
              </text>
              <text class="pet-detail__rank-score">{{ weeklyRank.likeCount }} 赞</text>
              <pm-icon name="arrow-left" :size="22" :rotate="180" />
            </view>
          </template>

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
              <text v-if="pet.photos?.length" class="pet-detail__section-meta">
                {{ wallLayout.count }} 格
              </text>
            </view>
            <pm-button
              v-if="isOwner"
              size="small"
              variant="ghost"
              @click="openWall"
            >
              布置照片墙
            </pm-button>
          </view>

          <pet-photo-wall
            v-if="pet.photos?.length"
            :photos="pet.photos"
            :wall="wall"
            :cover-id="pet.photos.find(photo => photo.url === pet.avatarUrl)?.id || ''"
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
              开始布置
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
        <pm-footer v-if="pet && !isLoading && !errorMessage">
          <view class="pet-detail__footer-action">
            <pm-button
              class="pet-detail__like-button"
              :style="isLiked
                ? {
                  '--pm-button-background': 'var(--pm-color-primary-selected)', '--pm-button-color': 'var(--pm-color-primary-strong)',
                }
                : undefined"
              block
              :loading="isLikeSubmitting"
              :aria-label="isLiked ? '取消点赞' : '点赞'"
              @click="handleLike"
            >
              <pm-icon name="unlike" :size="34" />
              <text>{{ isLiked ? '已喜欢' : '喜欢它' }}</text>
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import PetPhotoWall from '@/components/business/pet-photo-wall/index.vue'
import { formatDate } from '@/utils/format'
import { usePetDetail } from './usePetDetail'

const {
  pet, popularity, isLoading, isPopularityLoading, isLikeSubmitting,
  errorMessage, popularityError, contentHeight, isOwner, ownerName,
  speciesLabel, genderLabel, ageText, companionDays, wall, wallLayout,
  weeklyRank, hasWeeklyRank, isLiked, entries, loadPet, loadPopularity,
  handleLike, previewPhoto, openOwnerProfile, openWall, openRanking,
  openEntry, openShareCard,
} = usePetDetail()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
