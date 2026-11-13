<template>
  <app-shell>
    <view class="compose-page pm-page">
      <pm-navbar
        title="发布动态"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="compose-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="compose-page__content pm-container pm-animate-fade-in">
          <text class="pm-eyebrow">A MOMENT WORTH KEEPING</text>

          <pm-input
            v-model="content"
            class="compose-page__editor"
            variant="plain"
            placeholder="今天，它又带来了什么小小的快乐？"
            textarea
            :maxlength="1000"
            :hint="`${content.length}/1000`"
          />

          <view class="compose-page__section">
            <view class="compose-page__section-heading">
              <text>留住这一刻</text>
              <text>1～9 张</text>
            </view>
            <image-picker
              v-model="images"
              :max="9"
              :disabled="isSubmitting"
            />
            <text class="compose-page__helper">
              第一张照片会成为动态封面，点击图片可以预览。
            </text>
          </view>

          <view class="compose-page__divider" aria-hidden="true" />

          <view class="compose-page__section">
            <view class="compose-page__section-heading">
              <text>关联宠物</text>
              <text>可选</text>
            </view>
            <view
              class="pet-link"
              aria-role="button"
              :aria-label="selectedPet
                ? `已关联${selectedPet.name}，点击更换`
                : '选择关联宠物'"
              @tap="openPetPicker"
            >
              <pm-avatar
                v-if="selectedPet"
                :src="selectedPet.avatarUrl"
                :name="selectedPet.name"
                :size="72"
              />
              <view
                v-else
                class="pet-link__placeholder"
                aria-hidden="true"
              >
                <pm-icon name="paw" :size="34" />
              </view>

              <view class="pet-link__copy">
                <text class="pet-link__title">
                  {{ selectedPet?.name || '选择一只宠物' }}
                </text>
                <text class="pet-link__description">
                  {{ selectedPet
                    ? `${selectedPet.breed} · 点击更换`
                    : '让这条日常出现在它的个宠空间' }}
                </text>
              </view>

              <pm-icon
                name="arrow-left"
                :size="26"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <view v-if="petLoadError" class="compose-page__pet-error">
              <pm-icon name="alert-circle" :size="26" />
              <text>{{ petLoadError }}</text>
            </view>
          </view>

          <view
            v-if="submitError"
            class="compose-page__notice"
            role="alert"
          >
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ submitError }}</text>
          </view>
        </view>

        <pm-footer>
          <text class="compose-page__image-count">
            {{ images.length }} / 9 张
          </text>
          <view class="compose-page__submit">
            <pm-button
              block
              :loading="isSubmitting"
              :disabled="!images.length"
              @click="submit"
            >
              {{ publishButtonText }}
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>

      <pm-action-sheet
        v-model="isPetPickerVisible"
        title="关联宠物"
        :actions="petActions"
        @select="selectPet"
      />

      <pm-modal
        v-model="isLeaveModalVisible"
        title="要离开这次记录吗？"
        content="文字草稿会保存；已经选择的图片仅保留在当前页面。"
        confirm-text="离开"
        cancel-text="继续编辑"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ImagePicker from '@/components/business/image-picker/index.vue'
import { useComposePost } from './useComposePost'

const {
  content,
  contentHeight,
  images,
  selectedPet,
  isPetPickerVisible,
  isLeaveModalVisible,
  isSubmitting,
  publishButtonText,
  submitError,
  petLoadError,
  petActions,
  handleBack,
  confirmLeave,
  openPetPicker,
  selectPet,
  submit,
} = useComposePost()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
