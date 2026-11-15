<template>
  <app-shell>
    <view class="compose-vote compose-vote--secondary pm-page">
      <pm-page-heading
        class="compose-vote__heading"
        eyebrow="MAKE A CHOICE"
        title="听听，"
        accent="大家的选择。"
        tone="secondary"
      />

      <view class="compose-vote__editor">
        <compose-vote-editor
          :question="question"
          :options="options"
          :images="images"
          :duration-hours="durationHours"
          :duration-options="durationOptions"
          :selected-pet="selectedPet"
          height="100%"
          :is-submitting="isSubmitting"
          :submit-button-text="submitButtonText"
          :pet-load-error="petLoadError"
          footer-variant="floating"
          show-close
          @update:question="question = $event"
          @update:options="options = $event"
          @update:images="images = $event"
          @update:duration-hours="durationHours = $event"
          @add-option="addOption"
          @remove-option="removeOption"
          @open-pet-picker="openPetPicker"
          @submit="submit"
          @close="handleBack"
        />
      </view>

      <pm-action-sheet
        v-model="isPetPickerVisible"
        title="这是谁的日常"
        :actions="petActions"
        @select="selectPet"
      />

      <pm-modal
        v-model="isLeaveModalVisible"
        title="要离开这次提问吗？"
        content="问题、选项和设置会保存为草稿。"
        confirm-text="离开"
        cancel-text="继续编辑"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { onBackPress } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import ComposeVoteEditor from '@/components/business/compose/vote-editor/index.vue'
import { useComposeVote } from '@/composables/compose/useComposeVote'

const {
  question,
  options,
  images,
  durationHours,
  durationOptions,
  selectedPet,
  isPetPickerVisible,
  isLeaveModalVisible,
  isSubmitting,
  submitButtonText,
  hasUnsavedChanges,
  petLoadError,
  petActions,
  addOption,
  removeOption,
  selectPet,
  openPetPicker,
  handleBack,
  confirmLeave,
  submit,
} = useComposeVote()

onBackPress(() => {
  if (isSubmitting.value) {
    uni.$showToast('正在发起，请稍等一下')
    return true
  }

  if (!hasUnsavedChanges.value) return false

  handleBack()
  return true
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
