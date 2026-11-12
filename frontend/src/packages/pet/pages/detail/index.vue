<template>
  <app-shell>
    <view class="pet-detail pm-page">
      <pm-navbar :title="pet?.name || '宠物主页'">
        <template #right>
          <pm-button
            icon-only
            variant="ghost"
            aria-label="分享宠物主页"
            open-type="share"
          >
            <view class="share-mark" aria-hidden="true">
              <view class="share-mark__line share-mark__line--one" />
              <view class="share-mark__line share-mark__line--two" />
              <view class="share-mark__node share-mark__node--one" />
              <view class="share-mark__node share-mark__node--two" />
              <view class="share-mark__node share-mark__node--three" />
            </view>
          </pm-button>
        </template>
      </pm-navbar>

      <view v-if="isLoading" class="pet-detail__loading pm-container">
        <pm-skeleton width="100%" height="520" :radius="32" />
        <pm-skeleton width="60%" height="50" :radius="14" />
        <pm-skeleton width="100%" height="180" :radius="24" />
      </view>

      <view v-else-if="errorMessage" class="pet-detail__state pm-container">
        <pm-empty title="宠物资料加载失败" :description="errorMessage">
          <pm-button @click="loadPet">重新加载</pm-button>
        </pm-empty>
      </view>

      <scroll-view
        v-else-if="pet"
        class="pet-detail__scroll"
        scroll-y
        :style="{ height: contentHeight }"
      >
        <view class="pet-detail__content pm-container">
          <view class="pet-stage">
            <pm-image
              :src="pet.avatarUrl"
              width="100%"
              height="100%"
              :radius="0"
              :image-label="pet.name"
            />
            <view class="pet-stage__badge">
              <text class="pet-stage__name pm-font-lingxin">{{ pet.name }}</text>
              <text class="pet-stage__caption">今天也要好好陪伴</text>
            </view>
          </view>

          <view class="pet-detail__meta">
            <pm-tag :label="speciesLabel" tone="sage" />
            <pm-tag :label="genderLabel" variant="outline" />
            <pm-tag :label="pet.breed" variant="outline" />
            <pm-tag :label="ageText" tone="primary" />
          </view>

          <view
            v-if="pet.reminder?.nextCareDate"
            class="pet-detail__reminder"
            :class="`pet-detail__reminder--${pet.reminder.status}`"
          >
            <text class="pet-detail__reminder-title">健康提醒</text>
            <text class="pet-detail__reminder-text">{{ pet.reminder.label }}</text>
          </view>

          <view class="pet-detail__grid">
            <view
              v-for="entry in entries"
              :key="entry.label"
              class="pet-entry"
              @tap="openEntry(entry.path)"
            >
              <view class="pet-entry__mark" :class="`pet-entry__mark--${entry.tone}`">
                {{ entry.mark }}
              </view>
              <view class="pet-entry__copy">
                <text class="pet-entry__title">{{ entry.label }}</text>
                <text class="pet-entry__description">{{ entry.description }}</text>
              </view>
              <text class="pet-entry__arrow">›</text>
            </view>
          </view>

          <pm-button
            variant="outline"
            block
            @click="openAvatarEditor"
          >
            编辑形象
          </pm-button>

          <pm-button
            variant="ghost"
            block
            @click="openShareCard"
          >
            制作分享名片
          </pm-button>

          <pm-button
            variant="ghost"
            block
            @click="openEdit"
          >
            编辑档案
          </pm-button>
        </view>
      </scroll-view>
    </view>
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { usePageShare } from '@/composables/usePageShare'
import { fetchPetDetail } from '@/service/pet'
import { calculateAgeText } from '@/utils/format'
import { createSharePath } from '@/utils/share'

const petId = ref('')
const pet = ref(null)
const isLoading = ref(true)
const errorMessage = ref('')
const { totalHeight } = useNavbar()
const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const entries = computed(() => [
  {
    label: '档案',
    mark: '档',
    tone: 'primary',
    description: '基本资料与性格',
    path: `/packages/pet/pages/edit/index?petId=${petId.value}`,
  },
  {
    label: '疫苗驱虫',
    mark: '苗',
    tone: 'sage',
    description: '记录与到期提醒',
    path: `/packages/pet/pages/care/index?petId=${petId.value}`,
  },
  {
    label: '时间轴',
    mark: '时',
    tone: 'primary',
    description: '按月查看照片',
    path: `/packages/pet/pages/timeline/index?petId=${petId.value}`,
  },
  {
    label: '大事年表',
    mark: '记',
    tone: 'sage',
    description: '重要时刻回顾',
    path: `/packages/pet/pages/milestones/index?petId=${petId.value}`,
  },
])

const speciesLabel = computed(
  () =>
    ({
      cat: '猫猫',
      dog: '狗狗',
      other: '其他',
    })[pet.value?.species] || '其他',
)

const genderLabel = computed(
  () =>
    ({
      male: '男孩',
      female: '女孩',
    })[pet.value?.gender] || '未知',
)

const ageText = computed(() => calculateAgeText(pet.value?.birthday) || '年龄待补充')

usePageShare(() => ({
  title: `${pet.value?.name || '我的宠物'}的 Pets Me 主页`,
  path: createSharePath(
    '/packages/pet/pages/detail/index',
    { petId: petId.value },
  ),
  imageUrl: pet.value?.avatarUrl || '',
}))

async function loadPet() {
  if (!petId.value) return
  isLoading.value = true
  errorMessage.value = ''
  try {
    pet.value = await fetchPetDetail(petId.value)
  } catch (error) {
    errorMessage.value = error?.message || '请稍后重试'
  } finally {
    isLoading.value = false
  }
}

function openEntry(path) {
  uni.$router.navigateTo({ url: path })
}

function openEdit() {
  uni.$router.navigateTo({
    url: `/packages/pet/pages/edit/index?petId=${petId.value}`,
  })
}

function openAvatarEditor() {
  uni.$router.navigateTo({
    url: `/packages/editor/pages/editor/index?petId=${petId.value}`,
  })
}

function openShareCard() {
  uni.$router.navigateTo({
    url: `/packages/pet/pages/card/index?petId=${petId.value}`,
  })
}

onLoad(options => {
  petId.value = options.petId || ''
  loadPet()
})

onShow(() => {
  if (pet.value) loadPet()
  uni.showShareMenu?.({
    withShareTicket: true,
    menus: ['shareAppMessage', 'shareTimeline'],
  })
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
