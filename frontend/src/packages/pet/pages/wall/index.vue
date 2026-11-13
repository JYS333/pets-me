<template>
  <app-shell>
    <view class="pet-wall-page pm-page">
      <pm-navbar :title="pageTitle" />

      <scroll-view
        class="pet-wall-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="pet-wall-page__state pm-container">
          <pm-skeleton width="100%" height="420" :radius="28" />
          <pm-skeleton width="70%" height="32" :radius="12" />
        </view>

        <view
          v-else-if="errorMessage"
          class="pet-wall-page__state pm-container"
        >
          <pm-empty title="照片墙加载失败" :description="errorMessage">
            <pm-button @click="loadWall">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else-if="pet"
          class="pet-wall-page__content pm-container pm-animate-fade-in"
        >
          <text class="pm-eyebrow">LITTLE PIECES OF LIFE</text>
          <text class="pet-wall-page__title">{{ pet.name }}的照片墙</text>
          <text class="pet-wall-page__description">
            {{ photos.length }} 张照片 · 大小错落地放在一起
          </text>

          <view class="pet-wall-page__toolbar">
            <text>
              {{ isOwner ? '公开照片，可随时整理' : '主人公开的生活片段' }}
            </text>
            <pm-button
              v-if="isOwner"
              size="small"
              variant="ghost"
              @click="toggleManage"
            >
              {{ isManaging ? '完成' : '整理' }}
            </pm-button>
          </view>

          <view v-if="isAdding" class="pet-wall-page__upload">
            <view class="pet-wall-page__upload-heading">
              <text>选择要加入照片墙的照片</text>
              <text>最多 9 张</text>
            </view>
            <image-picker
              v-model="pendingImages"
              :max="9"
              :disabled="isUploading"
            />
          </view>

          <view
            v-if="actionError"
            class="pet-wall-page__notice"
            role="alert"
          >
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ actionError }}</text>
          </view>

          <pet-photo-wall
            v-if="photos.length"
            class="pet-wall-page__wall"
            :photos="photos"
            :managing="isOwner && isManaging"
            :cover-id="coverPhotoId"
            :image-label="pet.name"
            @preview="previewPhoto"
            @manage="openPhotoActions"
          />

          <pm-empty
            v-else
            title="照片墙还没有开始"
            :description="isOwner
              ? '慢慢收集，只属于它的小碎片。'
              : '主人还没有上传公开照片。'"
          >
            <pm-button v-if="isOwner" @click="startAdding">
              添加第一张照片
            </pm-button>
          </pm-empty>

          <text class="pet-wall-page__note">
            {{ isOwner
              ? '照片墙内容会公开展示。上传照片不会自动发布社区动态；设为封面也不会移除原图。'
              : '这里展示主人公开的生活片段。' }}
          </text>
        </view>

        <pm-footer v-if="pet && isOwner">
          <template v-if="isAdding">
            <pm-button
              class="pet-wall-page__cancel"
              variant="ghost"
              block
              :disabled="isUploading"
              @click="cancelAdding"
            >
              取消
            </pm-button>
            <view class="pet-wall-page__submit">
              <pm-button
                block
                :loading="isUploading"
                :disabled="!pendingImages.length"
                @click="uploadPhotos"
              >
                {{ isUploading ? '正在上传' : '上传照片' }}
              </pm-button>
            </view>
          </template>
          <pm-button v-else block @click="startAdding">
            添加照片
          </pm-button>
        </pm-footer>
      </scroll-view>

      <pm-action-sheet
        v-model="isPhotoMenuVisible"
        title="整理这张照片"
        :actions="photoActions"
        @select="handlePhotoAction"
      />

      <pm-modal
        v-model="isDeleteVisible"
        title="从照片墙移除？"
        content="照片会从公开照片墙移除，设备里的原图不会受到影响。"
        confirm-text="移除"
        cancel-text="取消"
        danger
        :loading="isSaving"
        @confirm="removeSelectedPhoto"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import ImagePicker from '@/components/business/image-picker/index.vue'
import PetPhotoWall from '@/components/business/pet-photo-wall/index.vue'
import { usePetWall } from './usePetWall'

const {
  pet,
  isLoading,
  errorMessage,
  actionError,
  isManaging,
  isPhotoMenuVisible,
  isDeleteVisible,
  isAdding,
  isUploading,
  isSaving,
  pendingImages,
  contentHeight,
  pageTitle,
  isOwner,
  photos,
  coverPhotoId,
  photoActions,
  loadWall,
  toggleManage,
  startAdding,
  cancelAdding,
  previewPhoto,
  openPhotoActions,
  handlePhotoAction,
  removeSelectedPhoto,
  uploadPhotos,
} = usePetWall()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
