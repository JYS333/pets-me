<template>
  <view class="timeline-editor-popup">
    <pm-popup
      :model-value="modelValue"
      max-height="80vh"
      :title="popupTitle"
      aria-label="编辑时间线记录"
      @update:model-value="requestClose"
    >
      <view class="timeline-editor">
        <view class="timeline-editor__intro">
          <text class="timeline-editor__eyebrow">
            {{ isEditingCare
              ? 'CARE, WELL RECORDED'
              : isAddingSpacetime
                ? 'SAME SCENE, ANOTHER MOMENT'
                : 'KEEP A LITTLE MOMENT' }}
          </text>
          <text class="timeline-editor__lead">
            {{ isAddingSpacetime
              ? `从《${spacetimeSourceTitle}》继续，记下这次的相似场景。`
              : `属于${petName || '它'}的一段日常。` }}
          </text>
        </view>

        <view v-if="isEditingCare" class="timeline-editor__source-note">
          <pm-icon :name="sourceIcon" :size="24" />
          <text>这条记录来自已完成的照顾事项，修改后会保留来源关联。</text>
        </view>
        <view
          v-else-if="isAddingSpacetime"
          class="timeline-editor__source-note"
        >
          <pm-icon name="flower" :size="24" />
          <text>保存后会与来源记录连成同一组「错位时空」。</text>
        </view>

        <view class="timeline-editor__fields">
          <pm-input
            v-model="form.content"
            label="这件小事与当时心情"
            placeholder="写下发生了什么，以及当时的心情"
            textarea
            :maxlength="1000"
            :error="contentError"
            :hint="`${form.content.length}/1000 · 文字或照片至少填写一项`"
            @blur="validateContent"
          />

          <view class="timeline-editor__time-field">
            <view class="timeline-editor__label-row">
              <text class="timeline-editor__label">发生时间</text>
              <text class="timeline-editor__required">可补写过去的事</text>
            </view>
            <view class="timeline-editor__time-row">
              <picker
                class="timeline-editor__picker"
                mode="date"
                :value="form.date"
                @change="form.date = $event.detail.value"
              >
                <view class="timeline-editor__time-control">
                  <pm-icon name="calendar" :size="26" />
                  <text>{{ form.date }}</text>
                </view>
              </picker>
              <picker
                class="timeline-editor__picker"
                mode="time"
                :value="form.time"
                @change="form.time = $event.detail.value"
              >
                <view class="timeline-editor__time-control">
                  <pm-icon name="calendar" :size="26" />
                  <text>{{ form.time }}</text>
                </view>
              </picker>
              <view
                class="timeline-editor__now"
                aria-role="button"
                aria-label="使用当前时间"
                @tap="useCurrentTime"
              >
                此刻
              </view>
            </view>
          </view>

          <view class="timeline-editor__photos">
            <view class="timeline-editor__label-row">
              <text class="timeline-editor__label">留几张照片</text>
              <text class="timeline-editor__required">
                最多 3 张 · 可调整顺序
              </text>
            </view>
            <image-picker
              v-model="form.photos"
              :max="3"
              :disabled="isSaving"
              sortable
            />
          </view>

          <view class="timeline-editor__visibility">
            <view class="timeline-editor__label-row">
              <text class="timeline-editor__label">单条可见性</text>
              <text class="timeline-editor__required">
                公开仍遵循整条时间线开关
              </text>
            </view>
            <picker
              mode="selector"
              :range="visibilityLabels"
              :value="visibilityIndex"
              @change="selectVisibility"
            >
              <view class="timeline-editor__visibility-control">
                <pm-icon
                  :name="form.visibility === 'public' ? 'visible' : 'invisible'"
                  :size="26"
                />
                <text>{{ visibilityLabels[visibilityIndex] }}</text>
                <pm-icon name="arrow-left" :size="22" :rotate="90" />
              </view>
            </picker>
          </view>
        </view>

        <view v-if="error" class="timeline-editor__error" role="alert">
          <pm-icon name="alert-circle" :size="28" />
          <text>{{ error }}</text>
        </view>
      </view>

      <template #footer>
        <view class="timeline-editor__actions">
          <view class="timeline-editor__action">
            <pm-button
              block
              variant="ghost"
              :disabled="isSaving"
              @click="requestClose"
            >
              取消
            </pm-button>
          </view>
          <view class="timeline-editor__action timeline-editor__action--main">
            <pm-button
              block
              icon="checked"
              :loading="isSaving"
              @click="submit"
            >
              {{ submitLabel }}
            </pm-button>
          </view>
        </view>
      </template>
    </pm-popup>

    <pm-modal
      v-model="isLeaveModalVisible"
      title="这段日常，还没记好"
      content="离开会放弃本次未保存的内容。"
      confirm-text="放弃并离开"
      cancel-text="继续编辑"
      danger
      @confirm="discardChanges"
    />
  </view>
</template>

<script setup>
import ImagePicker from '@/components/business/image-picker/index.vue'
import { useTimelineEditorForm } from '../useTimelineEditorForm'

const props = defineProps({
  modelValue: Boolean,
  event: {
    type: Object,
    default: null,
  },
  spacetimeSource: {
    type: Object,
    default: null,
  },
  petName: {
    type: String,
    default: '',
  },
  isSaving: Boolean,
  error: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'submit'])
const {
  form,
  contentError,
  isLeaveModalVisible,
  visibilityLabels,
  isEditingCare,
  isAddingSpacetime,
  spacetimeSourceTitle,
  sourceIcon,
  popupTitle,
  submitLabel,
  visibilityIndex,
  selectVisibility,
  validateContent,
  useCurrentTime,
  submit,
  requestClose,
  discardChanges,
} = useTimelineEditorForm(props, emit)
</script>

<style lang="scss" scoped>
@import './editor.scss';
</style>
