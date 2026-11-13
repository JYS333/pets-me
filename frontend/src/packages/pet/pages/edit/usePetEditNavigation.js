import { ref } from 'vue'
import { onBackPress } from '@dcloudio/uni-app'

export function usePetEditNavigation({
  isEdit,
  step,
  isSubmitting,
  hasUnsavedChanges,
}) {
  const isLeaveModalVisible = ref(false)
  let hasConfirmedLeave = false

  function leavePage() {
    hasConfirmedLeave = true
    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }
    uni.$router.switchTab({ url: '/pages/mine/index' })
  }

  function handleBack() {
    if (isSubmitting.value) {
      uni.$showToast('正在保存，请稍等一下')
      return
    }
    if (!isEdit.value && step.value === 1) {
      step.value = 0
      return
    }
    if (!hasUnsavedChanges.value) {
      leavePage()
      return
    }
    isLeaveModalVisible.value = true
  }

  function confirmLeave() {
    isLeaveModalVisible.value = false
    leavePage()
  }

  onBackPress(() => {
    if (hasConfirmedLeave) return false
    if (isSubmitting.value) {
      uni.$showToast('正在保存，请稍等一下')
      return true
    }
    if (!isEdit.value && step.value === 1) {
      step.value = 0
      return true
    }
    if (!hasUnsavedChanges.value) return false

    isLeaveModalVisible.value = true
    return true
  })

  return {
    isLeaveModalVisible,
    leavePage,
    handleBack,
    confirmLeave,
  }
}
