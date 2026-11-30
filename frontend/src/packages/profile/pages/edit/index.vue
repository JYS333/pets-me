<template>
  <app-shell>
    <view class="profile-edit pm-page">
      <pm-navbar
        title="编辑资料"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="profile-edit__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="profile-edit__state pm-container">
          <pm-skeleton width="132rpx" height="132" :radius="66" />
          <pm-skeleton width="56%" height="48" :radius="16" />
          <pm-skeleton width="100%" height="96" :radius="24" />
          <pm-skeleton width="100%" height="180" :radius="24" />
        </view>

        <view
          v-else-if="errorMessage"
          class="profile-edit__state pm-container"
        >
          <pm-empty title="资料加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadProfile">
              重新加载
            </pm-button>
          </pm-empty>
        </view>

        <view
          v-else
          class="profile-edit__content pm-container pm-animate-fade-in"
        >
          <view
            class="profile-edit__avatar-entry"
          >
            <button
              class="profile-edit__avatar-trigger"
              open-type="chooseAvatar"
              :disabled="isAvatarUploading || isSubmitting"
              :aria-disabled="isAvatarUploading || isSubmitting"
              aria-label="更换头像"
              hover-class="profile-edit__avatar-trigger--pressed"
              @chooseavatar="handleAvatarChoose"
            />
            <pm-avatar
              :src="form.avatarPreviewUrl || profile?.avatarUrl"
              :name="form.nickname || profile?.nickname"
              :size="132"
              :image-label="`${form.nickname || '我'}的头像`"
            />
            <view
              v-if="!isAvatarUploading"
              class="profile-edit__avatar-camera"
              aria-hidden="true"
            >
              <pm-icon
                name="camera"
                :size="24"
                color="var(--pm-color-surface)"
              />
            </view>
            <view
              v-else
              class="profile-edit__avatar-uploading"
              aria-hidden="true"
            >
              <pm-loading :size="30" text="" />
            </view>
          </view>

          <view class="profile-edit__section">
            <pm-input
              v-model="form.nickname"
              label="用户名"
              type="nickname"
              placeholder="填写 20 个字符以内的用户名"
              :maxlength="20"
              :required="true"
              :error="nicknameError"
              hint="点击输入框可直接选择微信昵称"
              @blur="validateNickname"
            />

            <profile-gender-field v-model="form.gender" />

            <view class="profile-edit__switch-row">
              <view class="profile-edit__switch-copy">
                <text class="profile-edit__field-label">展示性别</text>
                <text class="profile-edit__helper">
                  {{ genderVisibilityHint }}
                </text>
              </view>
              <pm-switch
                v-model="form.isGenderVisible"
                :disabled="form.gender === 0"
                aria-label="展示性别"
              />
            </view>

            <view class="profile-edit__date-field">
              <view class="profile-edit__label-row">
                <text class="profile-edit__field-label">生日</text>
                <text class="profile-edit__optional">选填</text>
              </view>
              <picker
                mode="date"
                :value="form.birthday"
                :start="birthdayMinDate"
                :end="birthdayMaxDate"
                @change="handleBirthdayChange"
              >
                <view
                  class="profile-edit__date-control"
                  aria-role="button"
                  aria-label="选择生日"
                >
                  <view class="profile-edit__date-value pm-inline-text pm-inline-text--sm">
                    <pm-icon
                      name="calendar"
                      :size="28"
                      color="var(--pm-color-secondary-strong)"
                    />
                    <text>{{ form.birthday || '不填写' }}</text>
                  </view>
                  <view
                    v-if="form.birthday"
                    class="profile-edit__date-clear"
                    aria-role="button"
                    aria-label="清除生日"
                    @tap.stop="clearBirthday"
                  >
                    清除
                  </view>
                  <pm-icon
                    v-else
                    name="arrow-left"
                    :size="24"
                    :rotate="180"
                    color="var(--pm-color-text-muted)"
                  />
                </view>
              </picker>
              <text class="profile-edit__helper">
                生日只用于资料记录，不会在个人主页展示。
              </text>
            </view>
          </view>

          <view class="profile-edit__section">
            <pm-input
              v-model="form.bio"
              label="个性签名"
              placeholder="用一句话介绍自己"
              textarea
              :maxlength="60"
              :hint="`${form.bio.length}/60`"
            />
          </view>

          <view v-if="saveError" class="profile-edit__notice" role="alert">
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ saveError }}</text>
          </view>
        </view>

        <pm-footer v-if="!isLoading && !errorMessage">
          <view class="profile-edit__footer-action">
            <pm-button
              block
              icon="checked"
              :loading="isSubmitting"
              :disabled="isAvatarUploading"
              @click="submit"
            >
              保存资料
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>

      <pm-modal
        v-model="isLeaveModalVisible"
        title="放弃修改？"
        content="当前修改还没有保存，离开后会丢失。"
        confirm-text="放弃修改"
        cancel-text="继续编辑"
        danger
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ProfileGenderField from './components/ProfileGenderField.vue'
import { useProfileEdit } from './useProfileEdit'

const {
  profile,
  form,
  isLoading,
  isSubmitting,
  isAvatarUploading,
  errorMessage,
  saveError,
  nicknameError,
  contentHeight,
  isLeaveModalVisible,
  genderVisibilityHint,
  birthdayMinDate,
  birthdayMaxDate,
  handleAvatarChoose,
  loadProfile,
  validateNickname,
  handleBirthdayChange,
  clearBirthday,
  submit,
  handleBack,
  confirmLeave,
} = useProfileEdit()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
