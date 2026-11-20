<template>
  <view class="mine-pets">
    <view class="mine-pets__heading">
      <text class="mine-pets__title pm-type-title-relaxed">
        我的宠物伙伴
      </text>
      <pm-button
        v-if="shouldShowAddEntry"
        class="mine-pets__add-entry"
        size="small"
        variant="bare"
        aria-label="添加宠物"
        @click="emit('create')"
      >
        <text class="mine-pets__add-plus" aria-hidden="true">＋</text>
        <text>添加</text>
      </pm-button>
      <text v-else-if="isLoggedIn" class="mine-pets__meta">
        {{ pets.length }} / 3
      </text>
    </view>

    <view
      v-if="!isLoggedIn && authStatus === 'unknown'"
      class="mine-pets__loading"
    >
      <pm-inline-loading
        text="正在确认你的身份"
        :min-height="220"
      />
    </view>

    <view
      v-else-if="!isLoggedIn"
      class="mine-pets__login"
      aria-role="button"
      aria-label="登录后添加宠物"
      hover-class="mine-pets__login--pressed"
      @tap="emit('login')"
    >
      <view class="mine-pets__brand" aria-hidden="true">
        <pm-brand :size="30" />
      </view>
      <view class="mine-pets__login-copy">
        <text class="mine-pets__login-title">把小伙伴放到这里</text>
        <text class="mine-pets__login-description">
          登录后即可添加和记录
        </text>
      </view>
      <pm-icon
        name="arrow-left"
        :size="20"
        :rotate="180"
        color="var(--pm-color-text-muted)"
      />
    </view>

    <view
      v-else-if="isLoading && !hasLoaded"
      class="mine-pets__loading"
    >
      <pm-inline-loading
        text="正在呼唤宠物伙伴"
        :min-height="220"
      />
    </view>

    <view
      v-else-if="errorMessage && !hasLoaded"
      class="mine-pets__error"
    >
      <view class="mine-pets__error-copy">
        <pm-icon name="alert-circle" :size="30" />
        <text>{{ errorMessage }}</text>
      </view>
      <pm-button size="small" variant="secondary" icon="retry" @click="emit('reload')">
        重新加载
      </pm-button>
    </view>

    <scroll-view
      v-else-if="pets.length"
      class="mine-pets__scroll"
      scroll-x
      :show-scrollbar="false"
    >
      <view class="mine-pets__track">
        <view
          v-for="pet in pets"
          :key="pet.id"
          class="pet-card"
          :class="`pet-card--${pet.gender || 'unknown'}`"
          aria-role="button"
          :aria-label="`进入${pet.name}的个宠空间`"
          hover-class="pet-card--pressed"
          @tap="emit('open', pet)"
        >
          <view class="pet-card__image">
            <pm-image
              :src="pet.avatarUrl"
              width="100%"
              height="100%"
              :radius="24"
              :image-label="pet.name"
            />
          </view>

          <view class="pet-card__copy">
            <view class="pet-card__title-row">
              <text class="pet-card__name">{{ pet.name }}</text>
              <pm-tag v-if="pet.myRole === 'member'" label="共养" tone="sage" size="small" />
              <pm-icon name="arrow-left" :size="20" :rotate="180" />
            </view>
            <view
              class="pet-card__meta pm-inline-text pm-inline-text--sm"
            >
              <text>{{ petAge(pet) }}</text>
              <pm-icon
                :name="petGenderIcon(pet.gender)"
                :size="20"
                :color="petGenderColor(pet.gender)"
                :aria-label="petGenderLabel(pet.gender)"
              />
            </view>
          </view>
        </view>

        <view
          v-if="canAdd"
          class="pet-add-card"
          aria-role="button"
          aria-label="添加宠物"
          hover-class="pet-add-card--pressed"
          @tap="emit('create')"
        >
          <text class="pet-add-card__plus" aria-hidden="true">＋</text>
          <text>添加小伙伴</text>
        </view>
      </view>
    </scroll-view>

    <pm-empty
      v-else
      class="mine-pets__empty"
      compact
      title="你的小伙伴，还没登场"
      description="添加它的名字，让记录从今天开始。"
    />
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { calculateAgeText } from '@/utils/format'

const props = defineProps({
  isLoggedIn: Boolean,
  authStatus: {
    type: String,
    default: 'guest',
  },
  pets: {
    type: Array,
    default: () => [],
  },
  isLoading: Boolean,
  hasLoaded: Boolean,
  errorMessage: {
    type: String,
    default: '',
  },
  canAdd: Boolean,
})

const emit = defineEmits(['login', 'reload', 'open', 'create'])

const shouldShowAddEntry = computed(() => {
  const isInitialStatePending =
    (props.isLoading && !props.hasLoaded) ||
    (props.errorMessage && !props.hasLoaded)

  return props.isLoggedIn &&
    props.canAdd &&
    !props.pets.length &&
    !isInitialStatePending
})

function petAge(pet) {
  return calculateAgeText(pet.birthday)
}

function petGenderLabel(gender) {
  if (gender === 'male') return '男孩'
  if (gender === 'female') return '女孩'
  return '未知'
}

function petGenderIcon(gender) {
  if (gender === 'male') return 'pets-male'
  if (gender === 'female') return 'pets-female'
  return 'paw'
}

function petGenderColor(gender) {
  if (gender === 'male') return 'var(--pm-color-male)'
  if (gender === 'female') return 'var(--pm-color-female)'
  return 'var(--pm-color-text-muted)'
}
</script>

<style lang="scss" scoped>
@import './pet-partner-section.scss';
</style>
