<template>
  <app-shell>
    <view class="pet-edit pm-page">
      <pm-navbar
        :title="pageTitle"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="pet-edit__scroll"
        scroll-y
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
            <pm-button @click="loadPet">重新加载</pm-button>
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
            @update:cover-images="coverImages = $event"
            @update:initial-photos="initialPhotos = $event"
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
                  aria-label="选择物种"
                  @tap="isSpeciesVisible = true"
                >
                  <view class="pet-select-row__copy">
                    <text class="pet-select-row__label">物种</text>
                    <text class="pet-select-row__value">{{ speciesLabel }}</text>
                  </view>
                  <pm-icon name="arrow-left" :size="24" :rotate="180" />
                </view>

                <pm-input
                  v-model="form.breed"
                  label="品种"
                  placeholder="不确定可以填写混血"
                  :required="true"
                  :maxlength="30"
                  :error="breedError"
                />

                <view
                  class="pet-select-row"
                  aria-role="button"
                  aria-label="选择性别"
                  @tap="isGenderVisible = true"
                >
                  <view class="pet-select-row__copy">
                    <text class="pet-select-row__label">性别</text>
                    <text class="pet-select-row__value">{{ genderLabel }}</text>
                  </view>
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
                  <pm-switch v-model="form.neutered" />
                </view>

                <view
                  class="pet-select-row"
                  aria-role="button"
                  aria-label="选择 MBTI"
                  @tap="isMbtiVisible = true"
                >
                  <view class="pet-select-row__copy">
                    <text class="pet-select-row__label">MBTI</text>
                    <text class="pet-select-row__value">{{ mbtiLabel }}</text>
                  </view>
                  <pm-icon name="arrow-left" :size="24" :rotate="180" />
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
                  <pm-icon
                    v-if="form.personality.includes(tag)"
                    name="checked-fill"
                    :size="24"
                  />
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
                label="介绍它的一句话"
                placeholder="例如：慢热一点，黏人很多。"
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

      <pet-edit-modals
        :species-visible="isSpeciesVisible"
        :gender-visible="isGenderVisible"
        :mbti-visible="isMbtiVisible"
        :leave-visible="isLeaveModalVisible"
        :species-actions="speciesActions"
        :gender-actions="genderActions"
        :mbti-actions="mbtiActions"
        @update:species-visible="isSpeciesVisible = $event"
        @update:gender-visible="isGenderVisible = $event"
        @update:mbti-visible="isMbtiVisible = $event"
        @update:leave-visible="isLeaveModalVisible = $event"
        @select-species="selectSpecies"
        @select-gender="selectGender"
        @select-mbti="selectMbti"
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
  breedError,
  tagError,
  saveError,
  coverImages,
  initialPhotos,
  speciesActions,
  genderActions,
  mbtiActions,
  personalityOptions,
  speciesLabel,
  genderLabel,
  mbtiLabel,
  isSpeciesVisible,
  isGenderVisible,
  isMbtiVisible,
  isLeaveModalVisible,
  footerMode,
  loadPet,
  selectSpecies,
  selectGender,
  selectMbti,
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
