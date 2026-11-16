<template>
  <app-shell>
    <view class="compose-page pm-page">
      <pm-page-heading
        class="compose-page__heading"
        eyebrow="CREATE SOMETHING"
        title="记录，"
        accent="这一刻。"
      />

      <view class="compose-page__editor">
        <compose-post-editor
          :content="content"
          :images="images"
          :selected-pet="selectedPet"
          height="100%"
          :is-submitting="isSubmitting"
          :publish-button-text="publishButtonText"
          :pet-load-error="petLoadError"
          footer-variant="floating"
          show-close
          @update:content="content = $event"
          @update:images="images = $event"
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
        title="要离开这次记录吗？"
        content="草稿会保存，图片仅在当前页面保留。"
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
import ComposePostEditor from '@/components/business/compose/post-editor/index.vue'
import { useComposePost } from '@/composables/compose/useComposePost'

const {
  content,
  images,
  selectedPet,
  isPetPickerVisible,
  isLeaveModalVisible,
  isSubmitting,
  hasUnsavedChanges,
  publishButtonText,
  petLoadError,
  petActions,
  handleBack,
  confirmLeave,
  openPetPicker,
  selectPet,
  submit,
} = useComposePost()

onBackPress(() => {
  if (isSubmitting.value) {
    uni.$showToast('正在发布，请稍等一下')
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
