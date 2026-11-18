<!-- 社区创作层与独立投票页共用同一份编辑器。 -->
<template>
  <view class="compose-editor compose-editor--vote">
    <scroll-view
      class="compose-editor__scroll"
      scroll-y
      :show-scrollbar="false"
      :style="{ height }"
    >
      <view class="compose-editor__content pm-container pm-animate-fade-in">
        <pm-input
          :model-value="question"
          variant="plain"
          placeholder="写下你想听听大家意见的问题"
          textarea
          :maxlength="100"
          :hint="`${question.length}/100`"
          @update:model-value="emit('update:question', $event)"
        />

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <view class="compose-editor__heading-title">
              <text>投票选项</text>
              <text class="pm-required-label compose-editor__required">REQUIRED</text>
            </view>
            <text class="compose-editor__meta">2～4 个</text>
          </view>

          <view class="compose-vote__options">
            <view
              v-for="(option, index) in options"
              :key="option.id"
              class="vote-option-row"
            >
              <text class="vote-option-row__letter" aria-hidden="true">
                {{ String.fromCharCode(65 + index) }}
              </text>
              <view class="vote-option-row__field">
                <pm-input
                  :model-value="option.text"
                  :placeholder="`填写选项 ${index + 1}`"
                  :aria-label="`选项 ${index + 1}`"
                  :maxlength="30"
                  @update:model-value="updateOptionText(index, $event)"
                />
              </view>
              <view
                v-if="options.length > 2"
                class="vote-option-row__remove"
                aria-role="button"
                :aria-label="`删除选项 ${index + 1}`"
                hover-class="vote-option-row__remove--pressed"
                @tap="emit('remove-option', index)"
              >
                <pm-icon name="close" :size="28" />
              </view>
            </view>
          </view>

          <view
            v-if="options.length < 4"
            class="compose-vote__add-option"
            aria-role="button"
            aria-label="添加一个选项"
            hover-class="compose-vote__add-option--pressed"
            @tap="emit('add-option')"
          >
            <text class="compose-vote__add-sign" aria-hidden="true">＋</text>
            <text>添加一个选项</text>
          </view>
        </view>

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <text>补充照片</text>
            <text class="compose-editor__meta">
              {{ images.length }}/3
            </text>
          </view>
          <image-picker
            :model-value="images"
            :max="3"
            :disabled="isSubmitting"
            @update:model-value="emit('update:images', $event)"
          />
          <text class="compose-editor__helper">
            最多 3 张，可不添加；点击已选图片可预览。
          </text>
        </view>

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <text>开放多久</text>
            <text class="compose-editor__meta">提交后不可改</text>
          </view>

          <view
            class="compose-vote__duration"
            aria-role="radiogroup"
            aria-label="投票持续时间"
          >
            <view
              v-for="duration in durationOptions"
              :key="duration.value"
              class="compose-vote__duration-item"
              :class="{
                'compose-vote__duration-item--active':
                  durationHours === duration.value,
              }"
              aria-role="radio"
              :aria-checked="durationHours === duration.value"
              @tap="emit('update:duration-hours', duration.value)"
            >
              <view
                v-if="durationHours === duration.value"
                class="compose-vote__duration-check"
                aria-hidden="true"
              >
                <pm-icon name="checked-fill" :size="24" />
              </view>
              <text>{{ duration.label }}</text>
            </view>
          </view>
        </view>

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <text>这是谁的日常</text>
          </view>
          <compose-pet-link
            :pet="selectedPet"
            empty-description="让关心它的人找到这里"
            @select="emit('open-pet-picker')"
          />

          <view v-if="petLoadError" class="compose-editor__pet-error">
            <pm-icon name="alert-circle" :size="26" />
            <text>{{ petLoadError }}</text>
          </view>
        </view>
      </view>

      <view
        v-if="!showFooter"
        class="compose-editor__tabbar-spacer"
        aria-hidden="true"
      />

      <pm-footer v-if="showFooter" :variant="footerVariant">
        <view class="compose-footer">
          <view class="compose-footer__submit">
            <pm-button
              block
              icon="publish"
              pill
              size="compact"
              :loading="isSubmitting"
              @click="emit('submit')"
            >
              {{ submitButtonText }}
            </pm-button>
          </view>
          <view
            v-if="showClose"
            class="compose-footer__close"
            aria-role="button"
            aria-label="关闭发布"
            hover-class="compose-footer__close--pressed"
            @tap="emit('close')"
          >
            <view
              class="compose-footer__close-mark"
              aria-hidden="true"
            />
          </view>
        </view>
      </pm-footer>
    </scroll-view>
  </view>
</template>

<script setup>
import ImagePicker from '@/components/business/image-picker/index.vue'
import ComposePetLink from '../pet-link/index.vue'

const props = defineProps({
  question: {
    type: String,
    default: '',
  },
  options: {
    type: Array,
    default: () => [],
  },
  images: {
    type: Array,
    default: () => [],
  },
  durationHours: {
    type: Number,
    default: 24,
  },
  durationOptions: {
    type: Array,
    default: () => [],
  },
  selectedPet: {
    type: Object,
    default: null,
  },
  height: {
    type: [String, Number],
    default: '100%',
  },
  isSubmitting: {
    type: Boolean,
    default: false,
  },
  petLoadError: {
    type: String,
    default: '',
  },
  submitButtonText: {
    type: String,
    default: '发起投票',
  },
  footerVariant: {
    type: String,
    default: 'page',
  },
  showClose: {
    type: Boolean,
    default: false,
  },
  showFooter: {
    type: Boolean,
    default: true,
  },
})

const emit = defineEmits([
  'update:question',
  'update:options',
  'update:images',
  'update:duration-hours',
  'add-option',
  'remove-option',
  'open-pet-picker',
  'submit',
  'close',
])

function updateOptionText(index, text) {
  const nextOptions = props.options.map((option, optionIndex) =>
    optionIndex === index
      ? { ...option, text }
      : option,
  )
  emit('update:options', nextOptions)
}
</script>

<style lang="scss" scoped>
@import '../editor.scss';
@import './index.scss';
</style>
