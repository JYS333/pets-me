<template>
  <app-shell>
    <view class="pet-wall-page pm-page">
      <pm-navbar
        :title="pageTitle"
        :intercept-back="true"
        @back="handleBack"
      />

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

        <pm-empty
          v-else-if="errorMessage"
          class="pet-wall-page__state pm-container"
          title="照片墙加载失败"
          :description="errorMessage"
        >
          <pm-button icon="retry" @click="loadWall">重新加载</pm-button>
        </pm-empty>

        <pm-empty
          v-else-if="permissionDenied"
          class="pet-wall-page__state pm-container"
          title="这里由主人维护"
          description="只有宠物主人可以调整照片墙布局。"
        >
          <pm-button icon="arrow-left" @click="handleBack">
            返回个宠空间
          </pm-button>
        </pm-empty>

        <view
          v-else-if="pet && isOwner"
          class="pet-wall-page__content pm-container pm-animate-fade-in"
        >
          <pm-page-heading
            embedded
            eyebrow="PIECES OF A LITTLE WORLD"
            title="把小日子，"
            accent="摆成喜欢的样子。"
          />
          <text class="pet-wall-page__lead">
            先选照片数量和构图；单图模式会将一张照片按宫格切割展示。
          </text>

          <view class="pet-wall-page__mode">
            <pm-tabs
              :model-value="draft.mode"
              :items="modeTabs"
              @change="setMode($event.value)"
            />
          </view>

          <view class="pet-wall-page__section-heading">
            <text>{{ draft.mode === 'single' ? '选择宫格数量' : '选择照片数量' }}</text>
            <text>{{ draft.mode === 'single' ? '只需 1 张原图' : '每个窗口一张照片' }}</text>
          </view>
          <view class="pet-wall-page__counts">
            <view
              v-for="option in countOptions"
              :key="option.value"
              class="pet-wall-page__count"
              :class="{
                'pet-wall-page__count--active': wallLayout.count === option.value,
              }"
              aria-role="button"
              :aria-label="option.label"
              @tap="setCount(option.value)"
            >
              {{ option.label }}
            </view>
          </view>

          <view class="pet-wall-page__preview">
            <pet-photo-wall
              :photos="allPhotos"
              :wall="previewWall"
              editing
              :image-label="pet.name"
              @preview="previewPhoto"
            />
          </view>
          <view class="pet-wall-page__preview-caption">
            <text>
              {{ draft.mode === 'single'
                ? '一张照片按各宫格坐标切割展示'
                : '每个宫格展示一张照片' }}
            </text>
            <text>
              {{ wallLayout.ratio[0] }}:{{ wallLayout.ratio[1] }}
              · {{ wallLayout.count }} 格
            </text>
          </view>

          <scroll-view class="pet-wall-page__layouts" scroll-x :show-scrollbar="false">
            <view class="pet-wall-page__layout-track">
              <view
                v-for="layout in layoutOptions"
                :key="layout.id"
                class="pet-wall-page__layout"
                :class="{
                  'pet-wall-page__layout--active': layout.id === draft.layoutId,
                }"
                aria-role="button"
                :aria-label="`选择布局${layout.name}`"
                @tap="setLayout(layout.id)"
              >
                <view
                  class="pet-wall-page__layout-thumb"
                  :style="layoutThumbStyle(layout)"
                >
                  <pet-photo-wall
                    :wall="{ ...previewWall, layoutId: layout.id }"
                    schematic
                    :image-label="layout.name"
                  />
                </view>
                <text>{{ layout.name }}</text>
              </view>
            </view>
          </scroll-view>

          <view class="pet-wall-page__tools">
            <pm-button
              icon="image"
              variant="secondary"
              @click="openPhotoPicker"
            >
              {{ draft.mode === 'single' ? '选择切割照片' : '挑选照片' }}
            </pm-button>
          </view>

          <view class="pet-wall-page__section-heading pet-wall-page__section-heading--gap">
            <text>宫格间隙</text>
            <text>固定使用最细间隙</text>
          </view>
          <view class="pet-wall-page__gaps">
            <view class="pet-wall-page__gap pet-wall-page__gap--active">细</view>
          </view>

          <view v-if="actionError" class="pet-wall-page__notice" role="alert">
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ actionError }}</text>
          </view>

          <text class="pet-wall-page__note">
            照片墙会公开展示。保存布置不会自动发布社区动态，也不会同步朋友圈。
          </text>
        </view>

        <pm-footer v-if="pet && isOwner && !isLoading && !errorMessage">
          <view class="pet-wall-page__footer-action">
            <pm-button
              block
              icon="download"
              :loading="isSaving"
              @click="saveWall"
            >
              {{ isSaving ? '正在保存' : '保存照片墙' }}
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>

      <pm-popup
        v-model="isPhotoPickerVisible"
        mode="bottom"
        :title="draft.mode === 'single' ? '选择一张切割原图' : '挑选照片'"
        :max-height="'88vh'"
      >
        <text class="pet-wall-page__picker-hint">
          {{ draft.mode === 'single'
            ? '这张照片会被切割到当前模板的每个宫格中。'
            : `请选择 ${pickerLimit} 张照片，分别放进每个宫格。` }}
        </text>
        <view class="pet-wall-page__photo-grid">
          <view
            v-for="photo in allPhotos"
            :key="photo.id"
            class="pet-wall-page__photo"
            :class="{
              'pet-wall-page__photo--active': getPickerPosition(photo.id),
            }"
            aria-role="button"
            :aria-label="getPickerPosition(photo.id)
              ? `已选择第 ${getPickerPosition(photo.id)} 张`
              : '选择这张照片'"
            @tap="togglePickerPhoto(photo.id)"
          >
            <pm-image
              :src="photo.url"
              width="100%"
              height="100%"
              :radius="20"
              mode="aspectFill"
              :image-label="`可选宠物照片`"
            />
            <text v-if="getPickerPosition(photo.id)">
              {{ getPickerPosition(photo.id) }}
            </text>
          </view>
        </view>
        <view class="pet-wall-page__picker-upload">
          <text>继续添加原图</text>
          <image-picker v-model="pendingImages" :max="9" :disabled="isSaving" />
        </view>
        <template #footer>
          <text class="pet-wall-page__picker-count">
            已选择 {{ pickerSelection.length }} / {{ pickerLimit }} 张
          </text>
          <pm-button
            block
            icon="image"
            :disabled="pickerSelection.length !== pickerLimit"
            @click="confirmPickerSelection"
          >
            放进照片墙
          </pm-button>
        </template>
      </pm-popup>

      <pm-modal
        v-model="isLeaveModalVisible"
        title="这次布置还没保存"
        content="当前照片、布局和模式可以继续编辑；离开后会恢复上一次保存的照片墙。"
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
import PetPhotoWall from '@/components/business/pet-photo-wall/index.vue'
import { usePetWall } from './usePetWall'

const modeTabs = [
  { label: '多图宫格', value: 'multi', tone: 'primary' },
  { label: '单图切割', value: 'single', tone: 'secondary' },
]

function layoutThumbStyle(layout) {
  const [width, height] = layout.ratio
  return { width: `${Math.min(100, (width / height) * 100)}%` }
}

const {
  pet, draft, isLoading, errorMessage, permissionDenied, isSaving,
  isLeaveModalVisible, isPhotoPickerVisible, actionError, contentHeight,
  pageTitle, isOwner, pendingImages, allPhotos, wallLayout, layoutOptions,
  countOptions, pickerSelection, pickerLimit, previewWall, loadWall, setCount,
  setLayout, setMode, openPhotoPicker, togglePickerPhoto, getPickerPosition,
  confirmPickerSelection, previewPhoto, saveWall, handleBack, confirmLeave,
} = usePetWall()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
