<template>
  <app-shell>
    <view class="care-page pm-page">
      <pm-navbar title="疫苗驱虫" />

      <scroll-view
        class="care-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="care-page__content pm-container pm-animate-fade-in">
          <pm-page-heading
            embedded
            eyebrow="A LITTLE CARE, EVERY DAY"
            title="照顾好每个明天"
          />
          <view class="care-page__heading">
            <text class="care-page__subtitle">
              {{ pet?.name || '它' }}的疫苗与驱虫记录
            </text>
            <pm-button
              size="small"
              variant="ghost"
              :icon="isFormVisible ? 'arrow-left' : 'calendar'"
              :icon-rotate="isFormVisible ? 270 : 0"
              @click="toggleForm"
            >{{ isFormVisible ? '收起' : '添加记录' }}</pm-button>
          </view>

          <view v-if="isFormVisible" class="care-form">
            <view
              class="care-form__type"
              aria-role="button"
              aria-label="选择记录类型"
              @tap="isTypeVisible = true"
            >
              <text>记录类型</text>
              <view>
                <text>{{ typeLabel }}</text>
                <pm-icon name="arrow-left" :size="22" :rotate="180" />
              </view>
            </view>

            <pm-input
              v-model="form.title"
              label="记录名称"
              placeholder="例如狂犬疫苗"
              :required="true"
              :error="titleError"
              :maxlength="40"
            />
            <pm-input
              v-model="form.productName"
              label="药品或产品"
              placeholder="可选"
              :maxlength="60"
            />

            <view class="care-form__dates">
              <picker
                mode="date"
                :value="form.happenedAt"
                @change="form.happenedAt = $event.detail.value"
              >
                <view class="care-form__date">
                  <text>记录日期</text>
                  <text>{{ form.happenedAt || '请选择' }}</text>
                </view>
              </picker>
            </view>

            <view v-if="saveError" class="care-page__notice" role="alert">
              <pm-icon name="alert-circle" :size="28" />
              <text>{{ saveError }}</text>
            </view>

            <pm-button block icon="download" :loading="isSaving" @click="saveRecord">
              保存记录
            </pm-button>
          </view>

          <view v-if="isLoading" class="care-page__loading">
            <pm-skeleton width="100%" height="180" :radius="24" />
            <pm-skeleton width="100%" height="180" :radius="24" />
          </view>

          <view
            v-else-if="errorMessage"
            class="care-page__state"
          >
            <pm-empty title="健康记录加载失败" :description="errorMessage">
              <pm-button icon="retry" @click="loadData">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!records.length"
            title="还没有健康记录"
            description="记录一次疫苗或驱虫，让下次照顾更从容。"
          >
            <pm-button icon="calendar" @click="toggleForm">添加第一条记录</pm-button>
          </pm-empty>

          <view v-else class="care-list">
            <view
              v-for="record in records"
              :key="record.id"
              class="health-record"
            >
              <view class="health-record__head">
                <pm-tag
                  :label="record.type === 'deworm' ? '驱虫' : '疫苗'"
                  :tone="record.type === 'deworm' ? 'sage' : 'primary'"
                  size="small"
                />
                <view
                  class="health-record__delete"
                  aria-role="button"
                  :aria-label="`删除记录：${record.title}`"
                  @tap="openDelete(record)"
                >
                  <pm-icon name="delete" :size="26" />
                </view>
              </view>
              <text class="health-record__title">{{ record.title }}</text>
              <text class="health-record__product">
                {{ record.productName || '未填写产品' }}
              </text>
              <view class="health-record__dates">
                <view>
                  <text>记录日期</text>
                  <text>{{ record.happenedAt || '未设置' }}</text>
                </view>
              </view>
            </view>
          </view>
        </view>
      </scroll-view>

      <pm-action-sheet
        v-model="isTypeVisible"
        title="选择记录类型"
        :actions="typeActions"
        @select="selectType"
      />

      <pm-modal
        v-model="isDeleteModalVisible"
        title="删除这条照顾记录？"
        :content="deleteModalContent"
        confirm-text="确认删除"
        cancel-text="保留"
        danger
        :loading="isDeleting"
        @confirm="confirmDelete"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { useNavbar } from '@/composables/useNavbar'
import { APP_EVENTS } from '@/constants'
import {
  addCareRecord,
  deleteCareRecord,
  fetchCareRecords,
  fetchPetDetail,
} from '@/service/pet'

const { totalHeight } = useNavbar()
const petId = ref('')
const pet = ref(null)
const records = ref([])
const isLoading = ref(true)
const isSaving = ref(false)
const isDeleting = ref(false)
const isFormVisible = ref(false)
const isTypeVisible = ref(false)
const isDeleteModalVisible = ref(false)
const deleteTarget = ref(null)
const deleteError = ref('')
const errorMessage = ref('')
const titleError = ref('')
const saveError = ref('')
const typeActions = [
  { label: '疫苗', value: 'vaccine' },
  { label: '驱虫', value: 'deworm' },
]
const form = reactive({
  type: 'vaccine',
  title: '',
  productName: '',
  happenedAt: '',
})

const contentHeight = computed(() => `calc(100vh - ${totalHeight}rpx)`)
const typeLabel = computed(() => (
  typeActions.find(item => item.value === form.type)?.label || '疫苗'
))
const deleteModalContent = computed(() => deleteError.value
  || '删除后，这条照顾记录和对应的时间线记录都会移除。')

function toggleForm() {
  isFormVisible.value = !isFormVisible.value
  saveError.value = ''
}

function selectType(action) {
  form.type = action.value
}

async function loadData() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const [petDetail, careRecords] = await Promise.all([
      fetchPetDetail(petId.value),
      fetchCareRecords(petId.value),
    ])
    pet.value = petDetail
    records.value = careRecords
  } catch {
    errorMessage.value = '健康记录暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

async function saveRecord() {
  if (isSaving.value) return
  titleError.value = form.title.trim() ? '' : '填写记录名称。'
  if (titleError.value) return

  isSaving.value = true
  saveError.value = ''
  try {
    await addCareRecord(petId.value, {
      ...form,
      title: form.title.trim(),
      productName: form.productName.trim(),
    })
    Object.assign(form, {
      type: 'vaccine',
      title: '',
      productName: '',
      happenedAt: '',
    })
    isFormVisible.value = false
    await loadData()
    uni.$emit(APP_EVENTS.PET_CHANGED)
    uni.$showToast('健康记录已保存')
  } catch {
    saveError.value = '保存没有成功，填写内容仍然保留。请再试一次。'
  } finally {
    isSaving.value = false
  }
}

function openDelete(record) {
  deleteTarget.value = record
  deleteError.value = ''
  isDeleteModalVisible.value = true
}

async function confirmDelete() {
  if (isDeleting.value || !deleteTarget.value) return
  isDeleting.value = true
  deleteError.value = ''
  try {
    await deleteCareRecord(petId.value, deleteTarget.value.id)
    records.value = records.value.filter(
      item => item.id !== deleteTarget.value.id,
    )
    isDeleteModalVisible.value = false
    deleteTarget.value = null
    uni.$emit(APP_EVENTS.PET_CHANGED)
    uni.$showToast('照顾记录已删除')
  } catch (error) {
    deleteError.value =
      error?.message || '删除没有成功，请稍后再试。'
  } finally {
    isDeleting.value = false
  }
}

onLoad(options => {
  petId.value = options.petId || ''
  loadData()
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
