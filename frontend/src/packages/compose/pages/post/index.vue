<template>
  <app-shell>
    <view class="compose-page pm-page">
      <pm-page-heading
        class="compose-page__heading"
        :eyebrow="isResubmitting ? 'REVISE & RESUBMIT' : 'CREATE SOMETHING'"
        :title="isResubmitting ? '修改后，' : '记录，'"
        :accent="isResubmitting ? '再提交一次。' : '这一刻。'"
      />

      <view class="compose-page__editor">
        <compose-post-editor
          :content="content"
          :images="images"
          :selected-pets="selectedPets"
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

      <post-pet-picker
        v-model="isPetPickerVisible"
        :pets="pets"
        :selected-ids="selectedPetIds"
        @confirm="confirmPetSelection"
      />

      <pm-modal
        v-model="isLeaveModalVisible"
        :title="isResubmitting ? '要停止重新提交吗？' : '要离开这次记录吗？'"
        :content="
          isResubmitting
            ? '当前修改不会覆盖原内容，原内容仍保留在审核结果中。'
            : '草稿会保存，图片仅在当前页面保留。'
        "
        confirm-text="离开"
        cancel-text="继续编辑"
        @confirm="confirmLeave"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { onBackPress, onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import ComposePostEditor from '@/components/business/compose/post-editor/index.vue'
import PostPetPicker from '@/components/business/compose/post-pet-picker/index.vue'
import { useComposePost } from '@/composables/compose/useComposePost'

const {
  content,
  images,
  pets,
  selectedPets,
  selectedPetIds,
  isPetPickerVisible,
  isLeaveModalVisible,
  isSubmitting,
  isResubmitting,
  hasUnsavedChanges,
  publishButtonText,
  petLoadError,
  handleBack,
  confirmLeave,
  openPetPicker,
  confirmPetSelection,
  initialize,
  submit,
} = useComposePost({ initializeOnMount: false })

onLoad(options => {
  initialize({ resubmitId: options?.resubmitId || '' })
})

onBackPress(() => {
  if (isSubmitting.value) {
    uni.$showToast(
      isResubmitting.value ? '正在重新提交，请稍等一下' : '正在发布，请稍等一下',
    )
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
