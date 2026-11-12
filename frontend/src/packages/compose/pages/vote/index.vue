<template>
  <app-shell>
    <view class="compose-vote pm-page">
      <pm-navbar title="发起投票" />

      <scroll-view
        class="compose-vote__scroll"
        scroll-y
        :style="{ height: scrollHeight }"
      >
        <view class="compose-vote__content pm-container">
          <pm-input
            v-model="question"
            label="你想问什么"
            placeholder="写下需要大家帮忙决定的问题"
            :maxlength="100"
            :hint="`${question.length}/100`"
          />

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
              <text>选项</text>
              <text>2～4 个</text>
            </view>
            <view class="compose-vote__options">
              <view
                v-for="(option, index) in options"
                :key="option.id"
                class="compose-vote__option"
              >
                <pm-input
                  v-model="option.text"
                  :placeholder="`选项 ${index + 1}`"
                  :maxlength="30"
                />
                <view
                  v-if="options.length > 2"
                  class="compose-vote__remove"
                  aria-role="button"
                  aria-label="删除选项"
                  @tap="removeOption(index)"
                >
                  ×
                </view>
              </view>
            </view>
            <pm-button
              v-if="options.length < 4"
              variant="ghost"
              block
              @click="addOption"
            >
              添加选项
            </pm-button>
          </view>

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
              <text>投票时长</text>
            </view>
            <view class="compose-vote__duration">
              <view
                v-for="duration in durationOptions"
                :key="duration"
                class="compose-vote__duration-item"
                :class="{
                  'compose-vote__duration-item--active': durationHours === duration,
                }"
                @tap="durationHours = duration"
              >
                {{ duration }} 小时
              </view>
            </view>
          </view>

          <view class="compose-vote__section">
            <view class="compose-vote__section-heading">
              <text>关联宠物</text>
              <text>可选</text>
            </view>
            <view class="compose-vote__select" @tap="isPetPickerVisible = true">
              <text>{{ selectedPet?.name || '选择一只宠物' }}</text>
              <text>{{ selectedPet?.breed || '不关联' }}</text>
            </view>
          </view>
        </view>
      </scroll-view>

      <view class="compose-vote__bottom pm-safe-bottom">
        <pm-button
          block
          :loading="isSubmitting"
          @click="submit"
        >
          发起投票
        </pm-button>
      </view>

      <pm-action-sheet
        v-model="isPetPickerVisible"
        title="关联宠物"
        :actions="petActions"
        @select="selectPet"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import AppShell from '@/components/business/app-shell/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import { fetchPets } from '@/service/pet'
import { createVote } from '@/service/vote'

const { totalHeight } = useNavbar()
const question = ref('')
const options = ref([
  { id: 'option-draft-1', text: '' },
  { id: 'option-draft-2', text: '' },
])
const durationHours = ref(24)
const durationOptions = [24, 48, 72]
const pets = ref([])
const selectedPet = ref(null)
const isPetPickerVisible = ref(false)
const isSubmitting = ref(false)
let optionSequence = 2

const scrollHeight = computed(
  () =>
    `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
)

const petActions = computed(() => [
  ...pets.value.map(pet => ({
    label: pet.name,
    value: pet.id,
    description: pet.breed,
  })),
  {
    label: '不关联宠物',
    value: 'none',
  },
])

function addOption() {
  if (options.value.length >= 4) return
  optionSequence += 1
  options.value.push({
    id: `option-draft-${optionSequence}`,
    text: '',
  })
}

function removeOption(index) {
  if (options.value.length <= 2) return
  options.value.splice(index, 1)
}

function selectPet(action) {
  selectedPet.value =
    action.value === 'none'
      ? null
      : pets.value.find(pet => pet.id === action.value) || null
}

async function submit() {
  if (isSubmitting.value) return
  if (!question.value.trim()) {
    uni.$showToast('请填写投票问题')
    return
  }

  const normalizedOptions = options.value
    .map(option => option.text.trim())
    .filter(Boolean)

  if (normalizedOptions.length < 2) {
    uni.$showToast('请至少填写两个选项')
    return
  }
  if (normalizedOptions.some(text => text.length > 30)) {
    uni.$showToast('每个选项不能超过 30 字')
    return
  }
  if (!(await requireAuthentication())) return

  isSubmitting.value = true
  try {
    await createVote({
      question: question.value.trim(),
      options: normalizedOptions,
      durationHours: durationHours.value,
      petId: selectedPet.value?.id || '',
      petSpecies: selectedPet.value?.species || 'other',
    })
    uni.$emit(APP_EVENTS.FEED_CHANGED)
    uni.$showToast('投票已发布')
    setTimeout(() => {
      uni.$router.switchTab({ url: '/pages/community/index' })
    }, 300)
  } catch (error) {
    uni.$showToast(error?.message || '发布失败')
  } finally {
    isSubmitting.value = false
  }
}

onMounted(async () => {
  try {
    pets.value = await fetchPets()
  } catch {
    pets.value = []
  }
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
