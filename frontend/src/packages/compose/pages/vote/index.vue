<template>
  <app-shell>
    <view class="compose-vote pm-page">
      <pm-navbar
        title="发起投票"
        intercept-back
        @back="handleBack"
      />

      <scroll-view
        class="compose-vote__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="compose-vote__content pm-container pm-animate-fade-in">
          <pm-input
            v-model="question"
            variant="plain"
            label="想问大家什么"
            placeholder="写下你想听听大家意见的问题"
            textarea
            :maxlength="100"
            :required="true"
            :error="questionError"
            :hint="`${question.length}/100`"
            @blur="validateQuestionField"
          />

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
              <text>投票选项</text>
              <text>2～4 个</text>
            </view>

            <view class="compose-vote__options">
              <view
                v-for="(option, index) in options"
                :key="option.id"
                class="vote-option-row"
              >
                <text class="vote-option-row__letter" aria-hidden="true">
                  {{ String.fromCharCode(65 + index) }}
                </text>
                <view class="vote-option-row__field">
                  <pm-input
                    v-model="option.text"
                    :placeholder="`填写选项 ${index + 1}`"
                    :aria-label="`选项 ${index + 1}`"
                    :maxlength="30"
                    :error="optionErrors[option.id] || ''"
                    @blur="validateOptionField(option)"
                  />
                </view>
                <view
                  v-if="options.length > 2"
                  class="vote-option-row__remove"
                  aria-role="button"
                  :aria-label="`删除选项 ${index + 1}`"
                  hover-class="vote-option-row__remove--pressed"
                  @tap="removeOption(index)"
                >
                  <pm-icon name="close" :size="28" />
                </view>
              </view>
            </view>

            <view
              v-if="options.length < 4"
              class="compose-vote__add-option"
              aria-role="button"
              aria-label="添加一个选项"
              hover-class="compose-vote__add-option--pressed"
              @tap="addOption"
            >
              <text class="compose-vote__add-sign" aria-hidden="true">＋</text>
              <text>添加一个选项</text>
            </view>
          </view>

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
              <text>开放多久</text>
              <text>单选 · 提交后不可修改</text>
            </view>

            <view
              class="compose-vote__duration"
              aria-role="radiogroup"
              aria-label="投票持续时间"
            >
              <view
                v-for="duration in durationOptions"
                :key="duration.value"
                class="compose-vote__duration-item"
                :class="{
                  'compose-vote__duration-item--active':
                    durationHours === duration.value,
                }"
                aria-role="radio"
                :aria-checked="durationHours === duration.value"
                @tap="durationHours = duration.value"
              >
                <pm-icon
                  v-if="durationHours === duration.value"
                  name="checked-fill"
                  :size="26"
                />
                <text>{{ duration.label }}</text>
              </view>
            </view>
          </view>

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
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
                    : '让关心它的人更容易找到这个问题' }}
                </text>
              </view>

              <pm-icon
                name="arrow-left"
                :size="26"
                :rotate="180"
                color="var(--pm-color-text-muted)"
              />
            </view>

            <view v-if="petLoadError" class="compose-vote__pet-error">
              <pm-icon name="alert-circle" :size="26" />
              <text>{{ petLoadError }}</text>
            </view>
          </view>

          <view
            v-if="submitError"
            class="compose-vote__notice"
            role="alert"
          >
            <pm-icon name="alert-circle" :size="30" />
            <text>{{ submitError }}</text>
          </view>

          <text class="compose-vote__note">
            每位参与者需选择一项，并填写不超过 200 字的理由。
          </text>
        </view>

        <pm-footer>
          <pm-button
            block
            :loading="isSubmitting"
            @click="submit"
          >
            {{ isSubmitting ? '正在发起' : '发起投票' }}
          </pm-button>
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
        title="要离开这次提问吗？"
        content="问题、选项、时长和关联宠物会保存为草稿。"
        confirm-text="离开"
        cancel-text="继续编辑"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import AppShell from '@/components/business/app-shell/index.vue'
import { useComposeVote } from './useComposeVote'

const {
  question,
  options,
  durationHours,
  durationOptions,
  selectedPet,
  isPetPickerVisible,
  isLeaveModalVisible,
  isSubmitting,
  questionError,
  optionErrors,
  submitError,
  petLoadError,
  petActions,
  contentHeight,
  addOption,
  removeOption,
  validateQuestionField,
  validateOptionField,
  selectPet,
  openPetPicker,
  handleBack,
  confirmLeave,
  submit,
} = useComposeVote()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
