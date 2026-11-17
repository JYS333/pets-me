<template>
  <app-shell>
    <view class="care-page pm-page">
      <pm-navbar title="健康管理" />

      <scroll-view
        class="care-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="care-page__content pm-container pm-animate-fade-in">
          <pm-page-heading embedded eyebrow="A LITTLE CARE, EVERY DAY" title="照顾好，" accent="每个明天。" />

          <view
            v-if="!errorMessage && (hasPetSwitcher || records.length)"
            class="care-page__controls"
          >
            <picker
              v-if="hasPetSwitcher"
              mode="selector"
              :range="petLabels"
              :value="petIndex"
              @change="selectPet"
            >
              <view class="care-page__pet-switch">
                <pm-icon name="paw" :size="24" />
                <text class="care-page__pet-switch-label">切换宠物</text>
                <text class="care-page__pet-switch-value">{{ pet?.name }}</text>
              </view>
            </picker>
            <picker
              v-if="records.length"
              class="care-page__filter-row"
              mode="selector"
              :range="filterLabels"
              :value="filterIndex"
              @change="selectFilter"
            >
              <view class="care-page__filter">
                <pm-icon name="filter" :size="24" />
                <text>{{ filterLabel }}</text>
              </view>
            </picker>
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

          <template v-else-if="records.length">
            <view v-if="visibleRecords.length" class="care-list">
              <care-record-card
                v-for="record in visibleRecords"
                :key="record.id"
                :record="record"
                @edit="openEdit"
                @delete="openDelete"
              />
            </view>
            <pm-empty
              v-else
              title="没有这个类型的记录"
              description="调整筛选条件后再看看。"
            />
          </template>
          <pm-empty
            v-else
            title="还没有健康记录"
            description="记录一次健康照顾，让下次照顾更从容。"
          />
        </view>

        <pm-footer v-if="!isLoading && !errorMessage">
          <view class="care-page__footer-action">
            <pm-button block @click="openForm">
              <view class="care-page__add-label">
                <text class="care-page__plus" aria-hidden="true">+</text>
                <text>添加记录</text>
              </view>
            </pm-button>
          </view>
        </pm-footer>
      </scroll-view>

      <pm-popup
        v-model="isFormVisible"
        mode="bottom"
        :title="formPopupTitle"
        max-height="80vh"
      >
        <view class="care-form">
          <picker
            mode="selector"
            :range="typeLabels"
            :value="typeIndex"
            @change="selectType"
          >
            <view class="care-form__type">
              <text>记录类型</text>
              <view>
                <text>{{ typeLabel }}</text>
                <pm-icon name="arrow-left" :size="22" :rotate="180" />
              </view>
            </view>
          </picker>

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

          <view v-if="saveError" class="care-page__notice" role="alert">
            <pm-icon name="alert-circle" :size="28" />
            <text>{{ saveError }}</text>
          </view>
        </view>
        <template #footer>
          <pm-button
            block
            icon="checked"
            :loading="isSaving"
            @click="saveRecord"
          >
            {{ editingRecord ? '保存修改' : '保存记录' }}
          </pm-button>
        </template>
      </pm-popup>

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
import AppShell from '@/components/business/app-shell/index.vue'
import CareRecordCard from './components/CareRecordCard.vue'
import { useCareRecords } from './useCareRecords'

const {
  pet,
  records,
  isLoading,
  isSaving,
  isDeleting,
  isFormVisible,
  editingRecord,
  isDeleteModalVisible,
  errorMessage,
  titleError,
  saveError,
  typeLabels,
  form,
  contentHeight,
  typeLabel,
  typeIndex,
  formPopupTitle,
  filterLabels,
  filterIndex,
  filterLabel,
  petLabels,
  petIndex,
  hasPetSwitcher,
  visibleRecords,
  deleteModalContent,
  loadData,
  openForm,
  openEdit,
  selectType,
  selectFilter,
  selectPet,
  saveRecord,
  openDelete,
  confirmDelete,
} = useCareRecords()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
