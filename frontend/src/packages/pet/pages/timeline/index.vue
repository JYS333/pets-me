<template>
  <app-shell>
    <view class="timeline-page pm-page">
      <pm-navbar title="时间线">
        <template #right>
          <pm-button
            v-if="isOwner"
            icon-only
            variant="bare"
            :disabled="isVisibilitySaving"
            :aria-label="visibility === 'public'
              ? '关闭其他用户可见'
              : '设置其他用户可见'"
            @click="toggleVisibility"
          >
            <pm-icon
              :name="visibility === 'public' ? 'visible' : 'invisible'"
              :size="32"
            />
          </pm-button>
        </template>
      </pm-navbar>

      <scroll-view
        class="timeline-page__scroll"
        scroll-y
        scroll-with-animation
        :scroll-into-view="focusedEventId"
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view class="timeline-page__content pm-container pm-animate-fade-in">
          <view v-if="!hasLoaded && isLoading" class="timeline-page__loading">
            <pm-skeleton width="100%" height="280" :radius="32" />
            <pm-skeleton width="100%" height="260" :radius="32" />
            <pm-skeleton width="100%" height="260" :radius="32" />
          </view>

          <template v-else>
            <timeline-header
              :pet="pet"
              :can-write="isCarer"
              @write="openEditor()"
            />

            <view
              v-if="!hasLoaded && errorMessage"
              class="timeline-page__state"
            >
              <pm-empty
                title="小日常，暂时没送到"
                :description="errorMessage"
              >
                <pm-button icon="retry" @click="loadData()">
                  重新加载
                </pm-button>
              </pm-empty>
            </view>

            <pm-empty
              v-else-if="hasLoaded && isPrivateForVisitor"
              title="这些日子，主人先收好了"
              :description="`${pet?.name || '它'}的时间线暂未公开，主人允许查看后会在这里展示。`"
            />

            <pm-empty
              v-else-if="hasLoaded && !events.length"
              title="第一件小事，也值得记下"
              :description="isCarer
                ? '写写它来到家的那一天，或留住今天的一个小瞬间。'
                : '主人还没有留下记录，往后的日常会慢慢丰富。'"
            >
              <pm-button
                v-if="isCarer"
                icon="edit"
                @click="openEditor()"
              >
                记下第一件小事
              </pm-button>
            </pm-empty>

            <view v-else-if="hasLoaded" class="timeline-chronicle">
              <view
                class="timeline-chronicle__line"
                aria-hidden="true"
              />
              <view
                v-for="group in groups"
                :key="group.key"
                class="timeline-month"
              >
                <view class="timeline-month__heading">
                  <text>{{ group.label }}</text>
                </view>

                <view
                  v-for="(event, index) in group.items"
                  :id="`timeline-event-${event.id}`"
                  :key="event.id"
                  class="timeline-month__event"
                >
                  <timeline-entry
                    :event="event"
                    :index="index"
                    :show-attribution="isCarer"
                    @open="openDetail"
                    @open-spacetime="openSpacetimeGroup"
                  />
                </view>
              </view>

              <view class="timeline-chronicle__end">
                <text class="pm-font-lingxin">从这里，开始一起长大。</text>
              </view>
            </view>
          </template>
        </view>
      </scroll-view>

      <timeline-detail-popup
        v-model="isDetailVisible"
        :event="detailEvent"
        :pet-name="pet?.name"
        :can-manage="canManageDetailEvent"
        :show-attribution="isCarer"
        @add-spacetime="openSpacetimeEditor"
        @edit="editDetailEvent"
        @remove="removeDetailEvent"
        @manage="manageSourceEvent"
      />

      <timeline-editor-popup
        :model-value="isEditorVisible"
        :event="editorEvent"
        :spacetime-source="spacetimeSourceEvent"
        :pet-name="pet?.name"
        :is-saving="isSaving"
        :error="saveError"
        @update:model-value="setEditorVisible"
        @submit="saveEvent"
      />

      <timeline-spacetime-popup
        :model-value="isSpacetimeVisible"
        :events="spacetimeGroup?.events || []"
        :is-loading="isSpacetimeLoading"
        :error="spacetimeError"
        :show-attribution="isCarer"
        @update:model-value="setSpacetimeVisible"
        @retry="loadSpacetimeGroup"
      />

      <pm-modal
        v-model="isDeleteModalVisible"
        title="删除这段日常？"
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
import TimelineHeader from './components/TimelineHeader.vue'
import TimelineEntry from './components/TimelineEntry.vue'
import TimelineDetailPopup from './components/TimelineDetailPopup.vue'
import TimelineEditorPopup from './components/TimelineEditorPopup.vue'
import TimelineSpacetimePopup from './components/TimelineSpacetimePopup.vue'
import { usePetTimeline } from './usePetTimeline'

const {
  pet,
  events,
  groups,
  isLoading,
  hasLoaded,
  errorMessage,
  visibility,
  isOwner,
  isCarer,
  isPrivateForVisitor,
  isVisibilitySaving,
  detailEvent,
  canManageDetailEvent,
  isDetailVisible,
  editorEvent,
  spacetimeSourceEvent,
  isEditorVisible,
  isSaving,
  saveError,
  isDeleteModalVisible,
  isDeleting,
  deleteModalContent,
  contentHeight,
  focusedEventId,
  loadData,
  openEditor,
  openSpacetimeEditor,
  setEditorVisible,
  saveEvent,
  openDetail,
  editDetailEvent,
  removeDetailEvent,
  manageSourceEvent,
  confirmDelete,
  toggleVisibility,
  isSpacetimeVisible,
  spacetimeGroup,
  isSpacetimeLoading,
  spacetimeError,
  openSpacetimeGroup,
  loadSpacetimeGroup,
  setSpacetimeVisible,
} = usePetTimeline()
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
