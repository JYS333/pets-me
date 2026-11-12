<template>
  <app-shell>
    <view class="care-page pm-page">
      <pm-navbar title="疫苗驱虫" />

      <view class="care-page__content pm-container">
        <view class="care-page__heading">
          <text>{{ pet?.name }} 的健康记录</text>
          <pm-button size="small" @click="toggleForm">
            {{ isFormVisible ? '收起' : '添加记录' }}
          </pm-button>
        </view>

        <view v-if="isFormVisible" class="care-form">
          <view class="care-form__type" @tap="isTypeVisible = true">
            <text>类型</text>
            <text>{{ typeLabel }}</text>
          </view>
          <pm-input
            v-model="form.title"
            label="记录名称"
            placeholder="例如狂犬疫苗"
            :required="true"
          />
          <pm-input
            v-model="form.productName"
            label="药品或产品"
            placeholder="可选"
          />
          <view class="care-form__dates">
            <picker mode="date" :value="form.happenedAt" @change="form.happenedAt = $event.detail.value">
              <view class="care-form__date">
                <text>记录日期</text>
                <text>{{ form.happenedAt || '请选择' }}</text>
              </view>
            </picker>
            <picker mode="date" :value="form.nextDueAt" @change="form.nextDueAt = $event.detail.value">
              <view class="care-form__date">
                <text>下次到期</text>
                <text>{{ form.nextDueAt || '请选择' }}</text>
              </view>
            </picker>
          </view>
          <pm-button block :loading="isSaving" @click="saveRecord">
            保存记录
          </pm-button>
        </view>

        <view v-if="isLoading" class="care-page__loading">
          <pm-skeleton width="100%" height="140" :radius="24" />
          <pm-skeleton width="100%" height="140" :radius="24" />
        </view>

        <pm-empty
          v-else-if="!records.length"
          title="还没有健康记录"
          description="添加疫苗或驱虫记录，方便查看下次到期时间。"
        />

        <view v-else class="care-list">
          <view
            v-for="record in records"
            :key="record.id"
            class="care-card"
          >
            <view class="care-card__top">
              <pm-tag
                :label="record.type === 'deworm' ? '驱虫' : '疫苗'"
                :tone="record.type === 'deworm' ? 'sage' : 'primary'"
                size="small"
              />
              <text class="care-card__date">{{ record.happenedAt }}</text>
            </view>
            <text class="care-card__title">{{ record.title }}</text>
            <text v-if="record.productName" class="care-card__product">
              {{ record.productName }}
            </text>
            <text v-if="record.nextDueAt" class="care-card__due">
              下次到期：{{ record.nextDueAt }}
            </text>
          </view>
        </view>
      </view>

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
import { addCareRecord, fetchCareRecords, fetchPetDetail } from '@/service/pet'

const petId = ref('')
const pet = ref(null)
const records = ref([])
const isLoading = ref(true)
const isSaving = ref(false)
const isFormVisible = ref(false)
const isTypeVisible = ref(false)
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

const typeLabel = computed(
  () => typeActions.find(item => item.value === form.type)?.label || '疫苗',
)

function toggleForm() {
  isFormVisible.value = !isFormVisible.value
}

function selectType(action) {
  form.type = action.value
}

async function loadData() {
  isLoading.value = true
  try {
    const [petDetail, careRecords] = await Promise.all([
      fetchPetDetail(petId.value),
      fetchCareRecords(petId.value),
    ])
    pet.value = petDetail
    records.value = careRecords
  } catch (error) {
    uni.$showToast(error?.message || '健康记录加载失败')
  } finally {
    isLoading.value = false
  }
}

async function saveRecord() {
  if (!form.title.trim()) {
    uni.$showToast('请填写记录名称')
    return
  }

  isSaving.value = true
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
    uni.$showToast('记录已保存')
  } catch (error) {
    uni.$showToast(error?.message || '保存失败')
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
.care-page {
  &__content {
    padding-top: var(--pm-space-5);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }

  &__heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 700;
  }

  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
    margin-top: var(--pm-space-5);
  }
}

.care-form {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-4);
  margin: var(--pm-space-5) 0;
  padding: var(--pm-space-5);
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &__type,
  &__date {
    display: flex;
    min-height: var(--pm-control-height);
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-2);
    padding: 0 var(--pm-space-4);
    color: var(--pm-color-text);
    font-size: 25rpx;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);

    text:last-child {
      color: var(--pm-color-text-secondary);
      font-size: 22rpx;
    }
  }

  &__dates {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: var(--pm-space-3);
  }

  &__date {
    align-items: flex-start;
    justify-content: center;
    flex-direction: column;
  }
}

.care-list {
  display: flex;
  flex-direction: column;
  gap: var(--pm-space-3);
  margin-top: var(--pm-space-5);
}

.care-card {
  padding: var(--pm-space-5);
  background: var(--pm-color-surface);
  border: 2rpx solid var(--pm-color-border);
  border-radius: var(--pm-radius-card);

  &__top {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__date,
  &__product,
  &__due {
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }

  &__title {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-text);
    font-size: 30rpx;
    font-weight: 650;
  }

  &__product {
    display: block;
    margin-top: 4rpx;
  }

  &__due {
    display: block;
    margin-top: var(--pm-space-3);
    color: var(--pm-color-secondary-strong);
  }
}
</style>
