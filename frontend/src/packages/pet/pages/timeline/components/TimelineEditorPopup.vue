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
            {{ isEditingCare ? 'CARE, WELL RECORDED' : 'KEEP A LITTLE MOMENT' }}
          </text>
        <text class="timeline-editor__lead">
          属于{{ petName || '它' }}的一段日常。
        </text>
        </view>

        <view v-if="isEditingCare" class="timeline-editor__source-note">
          <pm-icon name="vaccine" :size="24" />
          <text>这条记录来自已完成的照顾事项，修改后会保留来源关联。</text>
        </view>

        <view class="timeline-editor__fields">
          <pm-input
            v-model="form.title"
            label="这件小事"
            placeholder="比如，第一次主动靠过来"
            :required="true"
            :maxlength="40"
            :error="titleError"
            @blur="validateTitle"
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

          <pm-input
            v-model="form.body"
            label="写下当时的心情"
            placeholder="一点点具体的小事，已经足够珍贵。"
            textarea
            :maxlength="1000"
            :hint="`${form.body.length}/1000`"
          />

          <view class="timeline-editor__photos">
            <view class="timeline-editor__label-row">
              <text class="timeline-editor__label">留几张照片</text>
              <text class="timeline-editor__required">选填 · 最多 3 张</text>
            </view>
            <image-picker
              v-model="form.photos"
              :max="3"
              :disabled="isSaving"
            />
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
              icon="download"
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
import { computed, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import ImagePicker from '@/components/business/image-picker/index.vue'
import { createTimelineForm } from '../timelineModel'

const props = defineProps({
  modelValue: Boolean,
  event: {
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
const form = reactive(createTimelineForm())
const titleError = ref('')
const isLeaveModalVisible = ref(false)
const initialSnapshot = ref('')

const isEditing = computed(() => Boolean(props.event?.id))
const isEditingCare = computed(() => props.event?.origin === 'care')
const popupTitle = computed(() => {
  if (isEditingCare.value) return '修改照顾日常'
  return isEditing.value ? '修改这段日常' : '写一笔'
})
const submitLabel = computed(() => {
  if (isEditing.value) return '保存修改'
  return '记进时间线'
})

function resetForm() {
  Object.assign(form, createTimelineForm(props.event))
  titleError.value = ''
  initialSnapshot.value = JSON.stringify(form)
}

function validateTitle() {
  titleError.value = form.title.trim() ? '' : '给这件小事写一个标题吧。'
  return !titleError.value
}

function useCurrentTime() {
  const now = dayjs()
  form.date = now.format('YYYY-MM-DD')
  form.time = now.format('HH:mm')
}

function submit() {
  if (props.isSaving || !validateTitle()) return
  emit('submit', {
    title: form.title.trim(),
    body: form.body,
    date: form.date,
    time: form.time,
    photos: form.photos.map(photo => ({ ...photo })),
  })
}

function requestClose(visible) {
  if (props.isSaving) return
  const hasChanged =
    JSON.stringify(form) !== initialSnapshot.value
  if (visible || !initialSnapshot.value || !hasChanged) {
    emit('update:modelValue', visible)
    return
  }
  isLeaveModalVisible.value = true
}

function discardChanges() {
  isLeaveModalVisible.value = false
  emit('update:modelValue', false)
}

watch(
  () => [props.modelValue, props.event],
  ([visible, event], previous) => {
    const previousVisible = previous?.[0]
    const previousEvent = previous?.[1]
    if (visible && (!previousVisible || event !== previousEvent)) resetForm()
    if (!visible) isLeaveModalVisible.value = false
  },
)
</script>

<style lang="scss" scoped>
@import './editor.scss';
</style>
