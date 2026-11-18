<template>
  <app-shell>
    <view class="co-care pm-page">
      <pm-navbar title="共同养护" />

      <scroll-view
        class="co-care__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="co-care__content pm-container pm-animate-fade-in">
          <view v-if="isLoading" class="co-care__loading">
            <pm-skeleton width="100%" height="120" :radius="24" />
            <pm-skeleton width="100%" height="180" :radius="24" />
          </view>

          <pm-empty
            v-else-if="errorMessage"
            title="共同养护信息加载失败"
            :description="errorMessage"
          >
            <pm-button icon="retry" @click="loadOverview">
              重新加载
            </pm-button>
          </pm-empty>

          <template v-else-if="overview">
            <pm-page-heading
              embedded
              eyebrow="A WHOLE FAMILY"
              title="一起照顾，"
              accent="一起陪伴。"
            />

            <view class="co-care__pet-card">
              <view class="co-care__pet-cover">
                <pm-image
                  :src="overview.pet.avatarUrl"
                  width="100%"
                  height="100%"
                  :radius="24"
                  :image-label="overview.pet.name"
                />
              </view>
              <view class="co-care__pet-copy">
                <text class="co-care__pet-name">{{ overview.pet.name }}</text>
                <view class="co-care__pet-meta">
                  <pm-icon
                    v-if="petGenderIcon"
                    :name="petGenderIcon"
                    :size="22"
                    :color="petGenderColor"
                    :aria-label="petGenderLabel"
                  />
                  <text>{{ petGenderLabel }}</text>
                  <text aria-hidden="true">·</text>
                  <text>{{ petAge }}</text>
                </view>
              </view>
            </view>

            <view class="co-care__section">
              <view class="co-care__section-heading">
                <text>主养护人</text>
                <text>1 位</text>
              </view>
              <view
                class="co-care-person"
                aria-role="button"
                aria-label="查看主养护人主页"
                hover-class="co-care-person--pressed"
                @tap="openProfile(overview.admin)"
              >
                <pm-avatar
                  :src="overview.admin.avatarUrl"
                  :name="overview.admin.nickname"
                  :size="88"
                  :image-label="`${overview.admin.nickname}的头像`"
                />
                <view class="co-care-person__copy">
                  <view class="co-care-person__name-row">
                    <text class="co-care-person__name">
                      {{ overview.admin.nickname }}
                    </text>
                    <pm-tag label="主养护人" size="small" />
                  </view>
                  <text class="co-care-person__meta">
                    宠物档案、照片墙和时间线公开设置
                  </text>
                </view>
                <pm-tag
                  v-if="overview.admin.id === currentUserId"
                  label="当前"
                  tone="primary"
                  size="small"
                />
                <pm-icon
                  v-else
                  name="arrow-left"
                  :size="22"
                  :rotate="180"
                  color="var(--pm-color-text-muted)"
                />
              </view>
            </view>

            <view class="co-care__section">
              <view class="co-care__section-heading">
                <text>副养护人</text>
                <text>
                  {{ members.length }} / {{ overview.memberLimit }} 位
                </text>
              </view>
              <view v-if="members.length" class="co-care__member-list">
                <view
                  v-for="member in members"
                  :key="member.id"
                  class="co-care-person"
                  aria-role="button"
                  :aria-label="`查看${member.nickname}的养护信息`"
                  hover-class="co-care-person--pressed"
                  @tap="isAdmin ? openMemberMenu(member) : openProfile(member)"
                >
                  <pm-avatar
                    :src="member.avatarUrl"
                    :name="member.nickname"
                    :size="88"
                    :image-label="`${member.nickname}的头像`"
                  />
                  <view class="co-care-person__copy">
                    <view class="co-care-person__name-row">
                      <text class="co-care-person__name">{{ member.nickname }}</text>
                      <pm-tag label="副养护人" tone="sage" size="small" />
                    </view>
                    <text class="co-care-person__meta">
                      可查看全部时间线，并管理自己撰写的记录
                    </text>
                  </view>
                  <pm-tag
                    v-if="member.id === currentUserId"
                    label="当前"
                    tone="primary"
                    size="small"
                  />
                  <pm-button
                    v-else-if="isAdmin"
                    icon-only
                    variant="bare"
                    aria-label="管理副养护人"
                    @click.stop="openMemberMenu(member)"
                  >
                    <pm-icon name="more" :size="28" />
                  </pm-button>
                  <pm-icon
                    v-else
                    name="arrow-left"
                    :size="22"
                    :rotate="180"
                    color="var(--pm-color-text-muted)"
                  />
                </view>
              </view>
              <pm-empty
                v-else
                compact
                title="还没有副养护人"
                :description="isAdmin
                  ? '找到熟悉的人，一起照顾它。'
                  : '当前宠物还没有副养护人。'"
                :show-icon="false"
              />
            </view>

            <view class="co-care__section co-care__section--module">
              <text class="co-care__module-title pm-type-title-relaxed">
                养护权限
              </text>
              <view class="co-care-policy">
                <view class="co-care-policy__row">
                  <text>宠物档案、照片墙和健康记录</text>
                  <text>仅主养护人</text>
                </view>
                <view class="co-care-policy__row">
                  <text>查看时间线</text>
                  <text>主、副养护人</text>
                </view>
                <view class="co-care-policy__row">
                  <text>管理时间线记录</text>
                  <text>主养护人全部，副养护人仅自己</text>
                </view>
                <view class="co-care-policy__row">
                  <text>整条时间线对外公开</text>
                  <text>仅主养护人</text>
                </view>
              </view>
            </view>
          </template>
        </view>

        <pm-footer v-if="overview && (canInvite || isMember)">
          <view class="co-care__footer-action">
            <pm-button
              v-if="canInvite"
              block
              icon="member"
              @click="pickerVisible = true"
            >
              查找用户并绑定
            </pm-button>
            <pm-button
              v-else
              block
              variant="danger"
              icon="delete"
              @click="openLeave"
            >
              退出共同养护
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>

      <co-care-user-picker
        v-model="pickerVisible"
        :pet-id="petId"
        :overview="overview"
        :current-user-id="currentUserId"
        @bound="handleBound"
      />
      <pm-action-sheet
        v-model="memberMenuVisible"
        title="管理副养护人"
        :actions="memberMenuActions"
        @select="selectMemberMenu"
      />
      <pm-modal
        v-model="removeModalVisible"
        title="移除副养护人？"
        :content="removeModalContent"
        confirm-text="确认移除"
        cancel-text="取消"
        danger
        :loading="isSubmitting"
        @confirm="confirmRemove"
      />
      <pm-modal
        v-model="leaveModalVisible"
        title="退出共同养护？"
        :content="leaveModalContent"
        confirm-text="确认退出"
        cancel-text="取消"
        danger
        :loading="isSubmitting"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import CoCareUserPicker from './components/CoCareUserPicker.vue'
import { useCoCarePage } from './useCoCarePage'

const {
  petId, overview, isLoading, errorMessage, contentHeight,
  isAdmin, isMember, currentUserId, members, petAge,
  petGenderLabel, petGenderIcon, petGenderColor, canInvite,
  memberMenuVisible, memberMenuActions, removeModalVisible, leaveModalVisible,
  isSubmitting, removeModalContent, leaveModalContent, loadOverview,
  openProfile, openMemberMenu, selectMemberMenu, confirmRemove,
  openLeave, confirmLeave,
} = useCoCarePage()

const pickerVisible = ref(false)

function handleBound(updatedOverview) {
  overview.value = updatedOverview
}
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
