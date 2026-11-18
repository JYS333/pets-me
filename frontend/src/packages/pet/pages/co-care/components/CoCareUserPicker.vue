<template>
  <pm-popup
    :model-value="pickerVisible"
    mode="bottom"
    panel-height="86vh"
    max-height="86vh"
    aria-label="查找副养护人"
    :close-on-mask="!isBinding"
    @update:model-value="handleVisibility"
    @close="closePicker"
  >
    <view class="co-care-user-picker">
      <view class="co-care-user-picker__search">
        <pm-search-bar
          v-model="query"
          placeholder="搜索昵称或用户号"
          aria-label="搜索副养护人"
          :disabled="isBinding"
          @search="submitSearch"
        />
      </view>

      <view v-if="errorMessage" class="co-care-user-picker__error" role="alert">
        <view class="co-care-user-picker__error-copy">
          <pm-icon name="alert-circle" :size="26" />
          <text>{{ errorMessage }}</text>
        </view>
        <pm-button
          size="small"
          variant="secondary"
          icon="retry"
          :disabled="isBinding"
          @click="retrySearch"
        >
          重试
        </pm-button>
      </view>

      <view v-if="isSearching" class="co-care-user-picker__loading">
        <pm-skeleton width="100%" height="148" :radius="24" />
        <pm-skeleton width="100%" height="148" :radius="24" />
      </view>

      <pm-empty
        v-else-if="!query.trim()"
        compact
        title="查找副养护人"
        description="输入用户昵称或用户号开始搜索。"
        :show-icon="false"
      />

      <view v-else-if="users.length" class="co-care-user-picker__list">
        <view
          v-for="user in users"
          :key="user.id"
          class="co-care-user-card"
          :class="{
            'co-care-user-card--selected': user.id === selectedUserId,
            'co-care-user-card--disabled': !isSelectable(user),
          }"
          aria-role="button"
          :aria-label="`选择${user.nickname}`"
          :aria-selected="user.id === selectedUserId"
          :aria-disabled="!isSelectable(user)"
          hover-class="co-care-user-card--pressed"
          @tap="selectUser(user)"
        >
          <pm-avatar
            :src="user.avatarUrl"
            :name="user.nickname"
            :size="84"
            :image-label="`${user.nickname}的头像`"
          />
          <view class="co-care-user-card__copy">
            <view class="co-care-user-card__name-row">
              <text class="co-care-user-card__name">{{ user.nickname }}</text>
              <pm-tag
                v-if="userStatus(user)"
                :label="userStatus(user)"
                size="small"
              />
            </view>
            <text class="co-care-user-card__no">用户号 {{ user.userNo }}</text>
            <text v-if="user.bio" class="co-care-user-card__bio">
              {{ user.bio }}
            </text>
          </view>
          <pm-button
            size="compact"
            variant="secondary"
            @click.stop="openProfile(user)"
          >
            <pm-icon name="profile" :size="24" />
            <text>主页</text>
            <pm-icon name="arrow-left" :size="20" :rotate="180" />
          </pm-button>
        </view>
      </view>

      <pm-empty
        v-else-if="!errorMessage"
        compact
        title="没有找到相关用户"
        description="换一个昵称或用户号再试试。"
        :show-icon="false"
      />
    </view>

    <template #footer>
      <view class="co-care-user-picker__actions">
        <view class="co-care-user-picker__action">
          <pm-button
            block
            variant="ghost"
            :disabled="isBinding"
            @click="closePicker"
          >
            取消
          </pm-button>
        </view>
        <view class="co-care-user-picker__action">
          <pm-button
            block
            :disabled="!canSubmit"
            :loading="isBinding"
            @click="confirmSelection"
          >
            选择当前用户
          </pm-button>
        </view>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { toRef, watch } from 'vue'
import { useCoCareUserPicker } from '../useCoCareUserPicker'

const props = defineProps({
  modelValue: Boolean,
  petId: {
    type: String,
    default: '',
  },
  overview: {
    type: Object,
    default: null,
  },
  currentUserId: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'bound'])
const {
  pickerVisible,
  query,
  users,
  selectedUserId,
  isSearching,
  isBinding,
  errorMessage,
  canSubmit,
  isSelectable,
  userStatus,
  openPicker,
  closePicker,
  retrySearch,
  submitSearch,
  selectUser,
  openProfile,
  confirmSelection,
} = useCoCareUserPicker({
  petId: toRef(props, 'petId'),
  overview: toRef(props, 'overview'),
  currentUserId: toRef(props, 'currentUserId'),
  onBound: updatedOverview => emit('bound', updatedOverview),
})

watch(
  () => props.modelValue,
  visible => {
    if (visible) {
      openPicker()
    } else {
      closePicker()
    }
  },
  { immediate: true },
)

watch(pickerVisible, visible => {
  emit('update:modelValue', visible)
})

function handleVisibility(visible) {
  if (!visible) closePicker()
}
</script>

<style lang="scss" scoped>
@import './co-care-user-picker.scss';
</style>
