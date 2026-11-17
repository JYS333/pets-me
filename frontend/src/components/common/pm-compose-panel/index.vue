<!-- TabBar 全屏创作层，所有 Tab 页共用同一实例入口。 -->
<template>
  <view
    v-if="mounted"
    class="compose-panel"
    aria-role="dialog"
    aria-modal="true"
    aria-label="发布新内容"
  >
    <view
      class="compose-panel__mask"
      :class="{ 'compose-panel__mask--active': isActive }"
      aria-hidden="true"
      @touchmove.stop.prevent
      @tap="requestClose"
    />
    <view
      class="compose-panel__orb"
      :class="{ 'compose-panel__orb--active': isActive }"
      :style="orbStyle"
      aria-hidden="true"
    />

    <view
      class="compose-panel__content"
      :class="{ 'compose-panel__content--active': isContentVisible }"
    >
      <pm-page-heading
        class="compose-panel__heading"
        :eyebrow="composeHeading.eyebrow"
        :title="composeHeading.title"
        :accent="composeHeading.accent"
        :tone="composeHeading.tone"
      />

      <view class="compose-panel__body">
        <pm-tabs
          class="compose-panel__tabs"
          :model-value="composeMode"
          :items="modeTabItems"
          @update:model-value="selectMode"
        />
        <view class="compose-panel__stage">
          <compose-post-editor
            v-show="composeMode === 'post'"
            :content="postContent"
            :images="postImages"
            :selected-pets="postSelectedPets"
            height="100%"
            :is-submitting="isPostSubmitting"
            :publish-button-text="postButtonText"
            :pet-load-error="postPetLoadError"
            :show-footer="!usesTabBarComposeActions"
            footer-variant="floating"
            show-close
            @update:content="postContent = $event"
            @update:images="postImages = $event"
            @open-pet-picker="openPostPetPicker"
            @submit="submitPost"
            @close="requestClose"
          />

          <compose-vote-editor
            v-show="composeMode === 'vote'"
            :question="voteQuestion"
            :options="voteOptions"
            :images="voteImages"
            :duration-hours="voteDurationHours"
            :duration-options="voteDurationOptions"
            :selected-pet="voteSelectedPet"
            height="100%"
            :is-submitting="isVoteSubmitting"
            :submit-button-text="composeActionText"
            :pet-load-error="votePetLoadError"
            :show-footer="!usesTabBarComposeActions"
            footer-variant="floating"
            show-close
            @update:question="voteQuestion = $event"
            @update:options="voteOptions = $event"
            @update:images="voteImages = $event"
            @update:duration-hours="voteDurationHours = $event"
            @add-option="addVoteOption"
            @remove-option="removeVoteOption"
            @open-pet-picker="openVotePetPicker"
            @submit="submitVote"
            @close="requestClose"
          />
        </view>
      </view>

    </view>
  </view>

  <post-pet-picker
    v-if="mounted"
    v-model="isPostPetPickerVisible"
    :pets="postPets"
    :selected-ids="postSelectedPetIds"
    @confirm="confirmPostPetSelection"
  />
  <pm-action-sheet
    v-if="mounted"
    v-model="isVotePetPickerVisible"
    title="这是谁的日常"
    :actions="votePetActions"
    @select="selectVotePet"
  />
  <pm-modal
    v-if="mounted"
    v-model="isLeaveModalVisible"
    title="要收起创作面板吗？"
    content="尚未发布的内容会分别保存为发帖和投票草稿。"
    confirm-text="收起"
    cancel-text="继续编辑"
    @confirm="confirmClose"
  />
</template>

<script setup>
import {
  getCurrentInstance,
  onBeforeUnmount,
  ref,
} from 'vue'
import ComposePostEditor from '@/components/business/compose/post-editor/index.vue'
import ComposeVoteEditor from '@/components/business/compose/vote-editor/index.vue'
import PostPetPicker from '@/components/business/compose/post-pet-picker/index.vue'
import {
  COMPOSE_PANEL_CLOSE_REQUEST,
  COMPOSE_PANEL_OPEN,
  offComposePanelEvent,
  onComposePanelEvent,
} from '@/utils/composePanelEventBus'
import { useComposePanel } from './useComposePanel'

let usesTabBarComposeActions = false
// #ifdef MP-WEIXIN
usesTabBarComposeActions = true
// #endif

const visible = ref(false)
const initialComposeMode = ref('post')
const instance = getCurrentInstance()
const pageStack = getCurrentPages()
const pageRoute =
  instance?.proxy?.$page?.route ||
  pageStack[pageStack.length - 1]?.route ||
  ''

function isCurrentRoute(payload) {
  return Boolean(pageRoute) && (!payload?.route || payload.route === pageRoute)
}

function handleOpen(payload) {
  if (!isCurrentRoute(payload)) return
  initialComposeMode.value = payload?.mode === 'vote' ? 'vote' : 'post'
  visible.value = true
}

const {
  mounted,
  isActive,
  isContentVisible,
  isLeaveModalVisible,
  composeMode,
  modeTabItems,
  composeHeading,
  composeActionText,
  orbStyle,
  postContent,
  postImages,
  postPets,
  postSelectedPets,
  postSelectedPetIds,
  isPostPetPickerVisible,
  isPostSubmitting,
  postButtonText,
  postPetLoadError,
  openPostPetPicker,
  confirmPostPetSelection,
  submitPost,
  voteQuestion,
  voteOptions,
  voteImages,
  voteDurationHours,
  voteDurationOptions,
  voteSelectedPet,
  isVotePetPickerVisible,
  isVoteSubmitting,
  votePetLoadError,
  votePetActions,
  addVoteOption,
  removeVoteOption,
  openVotePetPicker,
  selectVotePet,
  submitVote,
  isAnySubmitting,
  confirmClose,
  selectMode,
  requestClose,
} = useComposePanel({
  isVisible: () => visible.value,
  getInitialMode: () => initialComposeMode.value,
  setVisible: value => {
    visible.value = value
  },
})

function handleCloseRequest(payload) {
  if (!isCurrentRoute(payload)) return
  requestClose()
}

onComposePanelEvent(COMPOSE_PANEL_OPEN, handleOpen)
onComposePanelEvent(COMPOSE_PANEL_CLOSE_REQUEST, handleCloseRequest)

onBeforeUnmount(() => {
  offComposePanelEvent(COMPOSE_PANEL_OPEN, handleOpen)
  offComposePanelEvent(COMPOSE_PANEL_CLOSE_REQUEST, handleCloseRequest)
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
