<template>
  <app-shell>
    <view class="pet-ranking pm-page">
      <pm-navbar title="宠物人气榜" />

      <view class="pet-ranking__toolbar pm-container">
        <pm-tabs
          class="pet-ranking__tabs"
          :model-value="activePeriod"
          :items="periodTabs"
          @change="selectPeriod($event.value)"
        />
        <view
          class="pet-ranking__filter pm-inline-text pm-inline-text--sm"
          :class="{ 'pet-ranking__filter--active': activeCategory !== 'all' }"
          aria-role="button"
          aria-label="筛选榜单一级分类"
          @tap="isFilterVisible = true"
        >
          <pm-icon name="filter" :size="30" />
          <text>筛选</text>
        </view>
      </view>

      <scroll-view
        class="pet-ranking__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="pet-ranking__content pm-container pm-animate-fade-in">
          <pm-page-heading
            embedded
            :eyebrow="activePeriod === 'week'
              ? 'LAST WEEK, WELL LOVED'
              : 'THE MONTHLY PORTRAIT'"
            title="被偏爱的，"
            accent="小可爱。"
          />

          <view v-if="isLoading" class="pet-ranking__loading">
            <pm-skeleton width="100%" height="430" :radius="48" />
            <pm-skeleton width="100%" height="120" :radius="24" />
            <pm-skeleton width="100%" height="120" :radius="24" />
          </view>

          <pm-empty
            v-else-if="errorMessage"
            class="pet-ranking__state"
            title="偏爱暂时没送到"
            :description="errorMessage"
          >
            <pm-button icon="retry" @click="loadRanking">重新加载</pm-button>
          </pm-empty>

          <pm-empty
            v-else-if="!items.length"
            class="pet-ranking__state"
            title="这一期，等它们登场"
            description="当前分类还没有这期已发布的排行，换一种小伙伴看看吧。"
          >
            <pm-button
              variant="secondary"
              icon="arrow-left"
              :icon-rotate="180"
              @click="activeCategory = 'all'; loadRanking()"
            >查看全部</pm-button>
          </pm-empty>

          <template v-else>
            <view class="pet-ranking__edition">
              <text class="pet-ranking__date">{{ dateRange }}</text>
              <view
                class="pet-ranking__rules pm-inline-text pm-inline-text--xs"
                aria-role="button"
                aria-label="查看榜单结算规则"
                @tap="isRulesVisible = true"
              >
                <text>统计规则</text>
                <pm-icon name="alert-circle" :size="24" />
              </view>
            </view>

            <view
              v-if="featuredPet"
              class="rank-feature"
              :class="`rank-feature--${activePeriod}`"
              aria-role="button"
              :aria-label="`查看第 ${featuredPet.rank} 名${featuredPet.name}`"
              @tap="openPet(featuredPet)"
            >
              <view class="rank-feature__photo">
                <pm-image
                  :src="featuredPet.photoUrl"
                  width="100%"
                  height="100%"
                  :radius="52"
                  mode="aspectFill"
                  :image-label="featuredPet.name"
                  :retryable="true"
                />
                <text
                  class="rank-feature__rank"
                  :class="`rank-feature__rank--${rankTone(0)}`"
                  :aria-label="`第 ${featuredPet.rank} 名`"
                >
                  {{ featuredPet.rank }}
                </text>
              </view>
              <view class="rank-feature__copy">
                <text class="rank-feature__name">{{ featuredPet.name }}</text>
                <text class="rank-feature__breed">{{ featuredPet.categoryName }}</text>
                <view class="rank-feature__score">
                  <text>{{ formatLikes(featuredPet.likeCount) }}</text>
                  <text>{{ activePeriod === 'week' ? '上周获赞' : '上月获赞' }}</text>
                </view>
              </view>
            </view>

            <view
              v-if="runnerPets.length"
              class="pet-ranking__runners"
            >
              <view
                v-for="(petItem, index) in runnerPets"
                :key="petItem.petId"
                class="rank-runner-card"
                aria-role="button"
                :aria-label="`查看第 ${petItem.rank} 名${petItem.name}`"
                @tap="openPet(petItem)"
              >
                <view class="rank-runner-card__photo">
                  <pm-image
                    :src="petItem.photoUrl"
                    width="100%"
                    height="100%"
                    :radius="20"
                    mode="aspectFill"
                    :image-label="petItem.name"
                  />
                  <text
                    class="rank-runner-card__rank"
                    :class="`rank-runner-card__rank--${rankTone(index + 1)}`"
                    :aria-label="`第 ${petItem.rank} 名`"
                  >
                    {{ petItem.rank }}
                  </text>
                </view>
                <view class="rank-runner-card__copy">
                  <text class="rank-runner-card__name">{{ petItem.name }}</text>
                  <text class="rank-runner-card__breed">{{ petItem.categoryName }}</text>
                  <text class="rank-runner-card__score">
                    {{ formatLikes(petItem.likeCount) }} 赞
                  </text>
                </view>
              </view>
            </view>

            <view class="pet-ranking__list">
              <view
                v-for="petItem in remainingPets"
                :key="petItem.petId"
                class="rank-row"
                aria-role="button"
                :aria-label="`查看第 ${petItem.rank} 名${petItem.name}`"
                @tap="openPet(petItem)"
              >
                <text class="rank-row__number">
                  {{ String(petItem.rank).padStart(2, '0') }}
                </text>
                <view class="rank-row__avatar">
                  <pm-image
                    :src="petItem.photoUrl"
                    width="100%"
                    height="100%"
                    :radius="20"
                    mode="aspectFill"
                    :image-label="petItem.name"
                  />
                </view>
                <view class="rank-row__copy">
                  <text class="rank-row__name">{{ petItem.name }}</text>
                  <text>{{ petItem.categoryName }}</text>
                </view>
                <view class="rank-row__score">
                  <text class="rank-row__score-value">
                    {{ formatLikes(petItem.likeCount) }}
                  </text>
                  <text>{{ activePeriod === 'week' ? '上周获赞' : '上月获赞' }}</text>
                </view>
              </view>
            </view>

            <text class="pet-ranking__end">
              每个认真喜欢，都算数。{{ '\n' }}已发布榜单不会随点赞实时变化。
            </text>
          </template>
        </view>

        <pm-footer v-if="!isLoading && !errorMessage && myPets.length">
          <swiper
            class="my-pet-dock"
            :autoplay="myPets.length > 1"
            :interval="5000"
            :duration="360"
            :circular="myPets.length > 1"
            @change="handleMyPetChange"
          >
            <swiper-item v-for="petItem in myPets" :key="petItem.petId">
              <view
                class="my-pet-dock__item"
                aria-role="button"
                :aria-label="`查看我的上榜宠物${petItem.name}`"
                @tap="openPet(petItem)"
              >
                <text class="my-pet-dock__rank">
                  {{ String(petItem.rank).padStart(2, '0') }}
                </text>
                <view class="my-pet-dock__avatar">
                  <pm-image
                    :src="petItem.photoUrl"
                    width="100%"
                    height="100%"
                    :radius="18"
                    mode="aspectFill"
                    :image-label="petItem.name"
                  />
                </view>
                <view class="my-pet-dock__copy">
                  <text class="my-pet-dock__name">{{ petItem.name }}</text>
                  <text>我的小伙伴 · {{ formatLikes(petItem.likeCount) }} 赞</text>
                </view>
                <pm-icon name="arrow-left" :size="24" :rotate="180" />
              </view>
            </swiper-item>
          </swiper>
        </pm-footer>
      </scroll-view>

      <pm-filter-sheet
        v-model="isFilterVisible"
        :groups="filterGroups"
        :value="activeFilterValue"
        @confirm="applyFilters"
      />

      <pm-modal
        v-model="isRulesVisible"
        title="每个喜欢，都算数"
        content="榜单统计宠物个体，按完整周期获赞数降序排列，同赞并列。榜单由后台定期生成并发布，发布后的名次和获赞数固定。"
        confirm-text="知道了"
        :show-cancel="false"
        @confirm="isRulesVisible = false"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { usePetRanking } from './usePetRanking'

const {
  periodTabs,
  activePeriod,
  activeCategory,
  items,
  featuredPet,
  runnerPets,
  remainingPets,
  myPets,
  contentHeight,
  isLoading,
  errorMessage,
  isFilterVisible,
  isRulesVisible,
  filterGroups,
  activeFilterValue,
  dateRange,
  loadRanking,
  selectPeriod,
  applyFilters,
  openPet,
  handleMyPetChange,
  formatLikes,
} = usePetRanking()

function rankTone(index) {
  return ['gold', 'silver', 'bronze'][index] || 'bronze'
}

</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
