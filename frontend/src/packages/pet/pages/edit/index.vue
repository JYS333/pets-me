<template>
  <app-shell>
    <view class="pet-edit pm-page" :aria-busy="isSubmitting">
      <pm-navbar
        :title="pageTitle"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="pet-edit__scroll"
        :scroll-y="!isSubmitting"
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view v-if="isLoading" class="pet-edit__state pm-container">
          <pm-skeleton width="100%" height="520" :radius="32" />
          <pm-skeleton width="72%" height="48" :radius="16" />
          <pm-skeleton width="100%" height="240" :radius="24" />
        </view>

        <view
          v-else-if="errorMessage"
          class="pet-edit__state pm-container"
        >
          <pm-empty title="档案加载失败" :description="errorMessage">
            <pm-button icon="retry" @click="loadPage">重新加载</pm-button>
          </pm-empty>
        </view>

        <view
          v-else
          class="pet-edit__content pm-container pm-animate-fade-in"
        >
          <view v-if="!isEdit" class="create-steps">
            <view
              class="create-steps__item"
              :class="{ 'create-steps__item--active': step === 0 }"
            >
              <text class="create-steps__index">1</text>
              <text>真实照片</text>
            </view>
            <view class="create-steps__line" aria-hidden="true" />
            <view
              class="create-steps__item"
              :class="{ 'create-steps__item--active': step === 1 }"
            >
              <text class="create-steps__index">2</text>
              <text>档案与标签</text>
            </view>
          </view>

          <pet-photo-step
            v-if="isEdit || step === 0"
            :cover-images="coverImages"
            :initial-photos="initialPhotos"
            :cover-error="coverError"
            :is-edit="isEdit"
            :wall-public="form.wallPublic"
            @update:cover-images="coverImages = $event"
            @update:initial-photos="initialPhotos = $event"
            @update:wall-public="form.wallPublic = $event"
          />

          <template v-if="isEdit || step === 1">
            <view class="pet-edit__section">
              <view class="pet-edit__section-heading">
                <text>基础档案</text>
                <text>公开可见</text>
              </view>

              <view class="pet-edit__fields">
                <pm-input
                  v-model="form.name"
                  label="名字"
                  placeholder="你平时怎么叫它？"
                  :required="true"
                  :maxlength="30"
                  :error="nameError"
                />

                <view
                  class="pet-select-row"
                  aria-role="button"
                  aria-label="选择宠物一级和二级分类"
                  @tap="isCategoryVisible = true"
                >
                  <text class="pet-select-row__label">分类</text>
                  <text class="pet-select-row__value">{{ categoryLabel }}</text>
                  <pm-icon name="arrow-left" :size="24" :rotate="180" />
                </view>
                <text v-if="categoryError" class="pet-edit__field-error">
                  {{ categoryError }}
                </text>
                <view
                  class="pet-select-row"
                  aria-role="button"
                  aria-label="选择性别"
                  @tap="isGenderVisible = true"
                >
                  <text class="pet-select-row__label">性别</text>
                  <text class="pet-select-row__value">{{ genderLabel }}</text>
                  <pm-icon name="arrow-left" :size="24" :rotate="180" />
                </view>
                <view class="pet-edit__dates">
                  <picker
                    mode="date"
                    :value="form.birthday"
                    @change="form.birthday = $event.detail.value"
                  >
                    <view class="pet-date-field">
                      <text class="pet-date-field__label">生日</text>
                      <text class="pet-date-field__value">
                        {{ form.birthday || '请选择' }}
                      </text>
                    </view>
                  </picker>
                  <picker
                    mode="date"
                    :value="form.homeDate"
                    @change="form.homeDate = $event.detail.value"
                  >
                    <view class="pet-date-field">
                      <text class="pet-date-field__label">到家日</text>
                      <text class="pet-date-field__value">
                        {{ form.homeDate || '请选择' }}
                      </text>
                    </view>
                  </picker>
                </view>

                <view class="pet-edit__switch-row">
                  <view>
                    <text class="pet-select-row__label">绝育状态</text>
                    <text class="pet-select-row__hint">仅自己可见</text>
                  </view>
                  <view class="pet-edit__switch-controls">
                    <pm-tag
                      class="pet-edit__switch-status"
                      :label="form.neutered ? '已绝育' : '未绝育'"
                      :tone="form.neutered ? 'highlight' : 'neutral'"
                      size="small"
                    />
                    <pm-switch v-model="form.neutered" aria-label="绝育状态" />
                  </view>
                </view>
                <view class="pet-edit__switch-row">
                  <view>
                    <text class="pet-select-row__label">公开绝育状态</text>
                    <text class="pet-select-row__hint">关闭后仅养护人可见</text>
                  </view>
                  <view class="pet-edit__switch-controls">
                    <pm-tag
                      class="pet-edit__switch-status"
                      :label="form.isNeuteredVisible ? '公开' : '仅自己'"
                      :tone="form.isNeuteredVisible ? 'highlight' : 'neutral'"
                      size="small"
                    />
                    <pm-switch
                      v-model="form.isNeuteredVisible"
                      aria-label="公开绝育状态"
                    />
                  </view>
                </view>
              </view>
            </view>

            <view class="pet-edit__section">
              <view class="pet-edit__section-heading">
                <text>关于它的标签</text>
                <text>选择 1～5 个</text>
              </view>
              <view class="pet-edit__tags">
                <view
                  v-for="tag in personalityOptions"
                  :key="tag"
                  class="pet-edit__tag"
                  :class="{ 'pet-edit__tag--active': form.personality.includes(tag) }"
                  aria-role="checkbox"
                  :aria-checked="form.personality.includes(tag)"
                  @tap="togglePersonality(tag)"
                >
                  <text>{{ tag }}</text>
                </view>
              </view>
              <text v-if="tagError" class="pet-edit__field-error">
                {{ tagError }}
              </text>
              <text class="pet-edit__helper">
                这些小特点，会展示在它的公开空间里。
              </text>
            </view>

            <view class="pet-edit__section">
              <pm-input
                v-model="form.intro"
                label="宠物描述"
                placeholder="写下它的性格、习惯或你喜欢的小瞬间。"
                textarea
                :maxlength="120"
                :hint="`${form.intro.length}/120`"
              />
            </view>

            <view
              v-if="saveError"
              class="pet-edit__notice"
              role="alert"
            >
              <pm-icon name="alert-circle" :size="30" />
              <text>{{ saveError }}</text>
            </view>
          </template>
        </view>

        <pet-edit-footer
          v-if="!isLoading && !errorMessage"
          :footer-mode="footerMode"
          :is-submitting="isSubmitting"
          @next="nextStep"
          @previous="previousStep"
          @submit="submit"
        />
      </scroll-view>

      <view
        v-if="isSubmitting"
        class="pet-edit__submitting-mask"
        aria-hidden="true"
        @touchmove.stop.prevent
        @tap.stop
      />

      <pet-edit-modals
        :category-visible="isCategoryVisible"
        :gender-visible="isGenderVisible"
        :leave-visible="isLeaveModalVisible"
        :category-tree="categoryTree"
        :selected-category-id="form.categoryId"
        :gender-actions="genderActions"
        @update:category-visible="isCategoryVisible = $event"
        @update:gender-visible="isGenderVisible = $event"
        @update:leave-visible="isLeaveModalVisible = $event"
        @select-category="selectCategory"
        @select-gender="selectGender"
        @confirm-leave="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import PetEditFooter from './components/PetEditFooter.vue'
import PetEditModals from './components/PetEditModals.vue'
import PetPhotoStep from './components/PetPhotoStep.vue'
import { usePetEdit } from './usePetEdit'

const {
  step,
  form,
  isEdit,
  isLoading,
  isSubmitting,
  pageTitle,
  contentHeight,
  errorMessage,
  coverError,
  nameError,
  categoryError,
  tagError,
  saveError,
  coverImages,
  initialPhotos,
  categoryTree,
  genderActions,
  personalityOptions,
  categoryLabel,
  genderLabel,
  isCategoryVisible,
  isGenderVisible,
  isLeaveModalVisible,
  footerMode,
  loadPage,
  selectCategory,
  selectGender,
  togglePersonality,
  nextStep,
  previousStep,
  submit,
  handleBack,
  confirmLeave,
} = usePetEdit()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
