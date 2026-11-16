import {
  computed,
  reactive,
  ref,
  watch,
} from 'vue'
import { onBackPress, onLoad } from '@dcloudio/uni-app'
import { useNavbar } from '@/composables/useNavbar'
import { fetchCurrentUser } from '@/service/auth'
import { updateCurrentProfile } from '@/service/profile'
import { useUserStore } from '@/store'

export function useProfileEdit() {
  const userStore = useUserStore()
  const { totalHeight } = useNavbar()
  const profile = ref(null)
  const isLoading = ref(true)
  const isSubmitting = ref(false)
  const errorMessage = ref('')
  const saveError = ref('')
  const nicknameError = ref('')
  const isLeaveModalVisible = ref(false)
  const hasLoadedForm = ref(false)
  const initialFormSnapshot = ref('')
  const form = reactive({
    nickname: '',
    gender: 0,
    isGenderVisible: false,
    birthday: '',
    bio: '',
  })

  const contentHeight = computed(
    () => `calc(100vh - ${totalHeight}rpx)`,
  )
  const hasUnsavedChanges = computed(
    () =>
      hasLoadedForm.value &&
      currentFormSnapshot() !== initialFormSnapshot.value,
  )
  const genderVisibilityHint = computed(() =>
    form.gender === 0
      ? '选择男生或女生后才可设置'
      : '开启后会显示在用户名右侧',
  )

  watch(
    () => form.gender,
    gender => {
      if (Number(gender) === 0) {
        form.isGenderVisible = false
      }
    },
  )

  function currentFormSnapshot() {
    return JSON.stringify({
      nickname: form.nickname.trim(),
      gender: Number(form.gender),
      isGenderVisible: Boolean(form.isGenderVisible),
      birthday: form.birthday,
      bio: form.bio.trim(),
    })
  }

  async function loadProfile() {
    if (!userStore.isLoggedIn) {
      isLoading.value = false
      errorMessage.value = '登录后才能编辑个人资料。'
      return
    }

    isLoading.value = true
    errorMessage.value = ''
    saveError.value = ''

    try {
      const currentUser = await fetchCurrentUser()
      profile.value = currentUser
      Object.assign(form, {
        nickname: currentUser.nickname || '',
        gender: [0, 1, 2].includes(Number(currentUser.gender))
          ? Number(currentUser.gender)
          : 0,
        isGenderVisible: Boolean(currentUser.isGenderVisible),
        birthday: currentUser.birthday || '',
        bio: currentUser.bio || '',
      })
      initialFormSnapshot.value = currentFormSnapshot()
      hasLoadedForm.value = true
    } catch {
      errorMessage.value = '个人资料暂时没有加载出来。'
    } finally {
      isLoading.value = false
    }
  }

  function validateNickname() {
    const nickname = form.nickname.trim()
    if (!nickname) {
      nicknameError.value = '填写用户名后才能保存。'
      return false
    }
    if (nickname.length > 20) {
      nicknameError.value = '用户名最多 20 个字符。'
      return false
    }
    nicknameError.value = ''
    return true
  }

  function handleBirthdayChange(event) {
    form.birthday = event.detail.value
  }

  function clearBirthday() {
    form.birthday = ''
  }

  function leavePage() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      uni.$router.navigateBack()
      return
    }
    uni.$router.switchTab({ url: '/pages/mine/index' })
  }

  function handleBack() {
    if (isSubmitting.value) return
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

  async function submit() {
    if (isSubmitting.value || !validateNickname()) return
    if (!(await userStore.waitForAuthentication())) return

    isSubmitting.value = true
    saveError.value = ''

    try {
      const updatedProfile = await updateCurrentProfile({
        nickname: form.nickname.trim(),
        gender: Number(form.gender),
        isGenderVisible:
          Number(form.gender) === 0 ? false : form.isGenderVisible,
        birthday: form.birthday,
        bio: form.bio.trim(),
      })
      userStore.setProfile(updatedProfile)
      initialFormSnapshot.value = currentFormSnapshot()
      uni.$showToast('资料已保存')
      setTimeout(leavePage, 300)
    } catch {
      saveError.value = '保存没有成功，填写内容仍然保留。请再试一次。'
    } finally {
      isSubmitting.value = false
    }
  }

  onLoad(loadProfile)

  onBackPress(() => {
    if (isSubmitting.value) return true
    if (!hasUnsavedChanges.value) return false
    isLeaveModalVisible.value = true
    return true
  })

  return {
    profile,
    form,
    isLoading,
    isSubmitting,
    errorMessage,
    saveError,
    nicknameError,
    contentHeight,
    isLeaveModalVisible,
    genderVisibilityHint,
    loadProfile,
    validateNickname,
    handleBirthdayChange,
    clearBirthday,
    submit,
    handleBack,
    confirmLeave,
  }
}
