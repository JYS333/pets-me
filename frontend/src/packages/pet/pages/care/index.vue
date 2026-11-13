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
          <text class="pm-eyebrow">A LITTLE CARE, EVERY DAY</text>
          <view class="care-page__heading">
            <view>
              <text class="care-page__title">照顾好每个明天</text>
              <text class="care-page__subtitle">
                {{ pet?.name || '它' }}的疫苗与驱虫记录
              </text>
            </view>
            <pm-button
              size="small"
              variant="ghost"
              @click="toggleForm"
            >
              {{ isFormVisible ? '收起' : '添加记录' }}
            </pm-button>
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
              <picker
                mode="date"
                :value="form.nextDueAt"
                @change="form.nextDueAt = $event.detail.value"
              >
                <view class="care-form__date">
                  <text>下次到期</text>
                  <text>{{ form.nextDueAt || '请选择' }}</text>
                </view>
              </picker>
            </view>

            <view v-if="saveError" class="care-page__notice" role="alert">
              <pm-icon name="alert-circle" :size="28" />
              <text>{{ saveError }}</text>
            </view>

            <pm-button block :loading="isSaving" @click="saveRecord">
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
              <pm-button @click="loadData">重新加载</pm-button>
            </pm-empty>
          </view>

          <pm-empty
            v-else-if="!records.length"
            title="还没有健康记录"
            description="记录一次疫苗或驱虫，让下次照顾更从容。"
          >
            <pm-button @click="toggleForm">添加第一条记录</pm-button>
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
                <pm-tag
                  :label="recordStatus(record).label"
                  :tone="recordStatus(record).tone"
                  size="small"
                />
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
                <view>
                  <text>下次到期</text>
                  <text>
                    {{ record.nextDueAt
                      ? formatDate(record.nextDueAt, 'YYYY-MM-DD')
                      : '未设置' }}
                  </text>
                </view>
              </view>
            </view>
          </view>

          <text class="care-page__note">
            提醒依据主人填写的下次到期日展示，具体接种与用药安排请遵循兽医建议。
          </text>
        </view>
      </scroll-view>

      <pm-action-sheet
        v-model="isTypeVisible"
        title="选择记录类型"
        :actions="typeActions"
        @select="selectType"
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
import { addCareRecord, fetchCareRecords, fetchPetDetail } from '@/service/pet'
import { formatDate } from '@/utils/format'

const { totalHeight } = useNavbar()
const petId = ref('')
const pet = ref(null)
const records = ref([])
const isLoading = ref(true)
const isSaving = ref(false)
const isFormVisible = ref(false)
const isTypeVisible = ref(false)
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
  nextDueAt: '',
})

const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}px)`,
)

const typeLabel = computed(
  () => typeActions.find(item => item.value === form.type)?.label || '疫苗',
)

function toggleForm() {
  isFormVisible.value = !isFormVisible.value
  saveError.value = ''
}

function selectType(action) {
  form.type = action.value
}

function recordStatus(record) {
  const dueTime = new Date(record.nextDueAt).getTime()
  if (!Number.isFinite(dueTime)) {
    return { label: '记录正常', tone: 'success' }
  }

  const remaining = dueTime - Date.now()
  if (remaining < 0) return { label: '已到期', tone: 'danger' }
  if (remaining <= 7 * 86400000) {
    return { label: `${Math.ceil(remaining / 86400000)} 天后到期`, tone: 'primary' }
  }
  return { label: '记录正常', tone: 'success' }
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
      nextDueAt: '',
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

onLoad(options => {
  petId.value = options.petId || ''
  loadData()
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
