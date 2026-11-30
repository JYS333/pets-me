<!-- 社区创作层与独立发帖页共用同一份编辑器。 -->
<template>
  <view class="compose-editor">
    <scroll-view
      class="compose-editor__scroll"
      scroll-y
      :show-scrollbar="false"
      :style="{ height }"
    >
      <view class="compose-editor__content pm-container pm-animate-fade-in">
        <pm-input
          :model-value="content"
          class="compose-editor__editor"
          label="正文"
          variant="plain"
          placeholder="今天，它又带来了什么小小的快乐？"
          required
          textarea
          :maxlength="1000"
          :error="contentError"
          :hint="`${content.length}/1000`"
          @update:model-value="emit('update:content', $event)"
          @blur="validateContent"
        />

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <view class="compose-editor__heading-title">
              <text>留住这一刻</text>
              <text class="pm-required-label compose-editor__required">REQUIRED</text>
            </view>
            <text class="compose-editor__meta">1～9 张</text>
          </view>
          <image-picker
            :model-value="images"
            :max="9"
            :disabled="isSubmitting"
            @update:model-value="emit('update:images', $event)"
          />
          <text class="compose-editor__helper">
            第一张将作为封面，可点击预览。
          </text>
        </view>

        <view class="compose-editor__divider" aria-hidden="true" />

        <view class="compose-editor__section">
          <view class="compose-editor__section-heading pm-type-title-relaxed">
            <text>这是谁的日常</text>
          </view>
          <compose-pet-link
            :pets="selectedPets"
            empty-description="让TA出现在大家的眼前"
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
              @click="requestSubmit"
            >
              {{ publishButtonText }}
            </pm-button>
          </view>
          <view
            v-if="showClose"
            class="compose-footer__close"
            aria-role="button"
            aria-label="关闭发帖"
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
import { ref, watch } from 'vue'
import ImagePicker from '@/components/business/image-picker/index.vue'
import ComposePetLink from '../pet-link/index.vue'
import {
  getFirstPostValidationMessage,
  getPostContentError,
} from '@/composables/compose/postValidation'

const props = defineProps({
  content: {
    type: String,
    default: '',
  },
  images: {
    type: Array,
    default: () => [],
  },
  selectedPets: {
    type: Array,
    default: () => [],
  },
  height: {
    type: [String, Number],
    default: '100%',
  },
  isSubmitting: {
    type: Boolean,
    default: false,
  },
  publishButtonText: {
    type: String,
    default: '发布动态',
  },
  petLoadError: {
    type: String,
    default: '',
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
  'update:content',
  'update:images',
  'open-pet-picker',
  'submit',
  'close',
])

const contentError = ref('')

function validateContent() {
  contentError.value = getPostContentError(props.content)
}

function requestSubmit() {
  const validationMessage = getFirstPostValidationMessage(
    props.content,
    props.images,
  )
  validateContent()
  if (validationMessage) {
    uni.$showToast(validationMessage)
    return
  }
  emit('submit')
}

watch(
  () => props.content,
  value => {
    if (contentError.value && !getPostContentError(value)) {
      contentError.value = ''
    }
  },
)
</script>

<style lang="scss" scoped>
@import '../editor.scss';
</style>
