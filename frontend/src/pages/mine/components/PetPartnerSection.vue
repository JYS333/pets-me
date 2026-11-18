<template>
  <view class="mine-pets">
    <view class="mine-pets__heading">
      <text class="mine-pets__title pm-type-title-relaxed">
        我的宠物伙伴
      </text>
      <text v-if="isLoggedIn" class="mine-pets__meta">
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
      compact
      title="你的小伙伴，还没登场"
      description="添加它的名字，让记录从今天开始。"
    >
      <pm-button size="small" icon="paw" @click="emit('create')">
        添加第一只宠物
      </pm-button>
    </pm-empty>
  </view>
</template>

<script setup>
import { calculateAgeText } from '@/utils/format'

defineProps({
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
.mine-pets {
  margin-top: var(--pm-space-7);

  &__heading {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--pm-space-3);
  }

  &__title {
    color: var(--pm-color-text);
    font-weight: 680;
  }

  &__meta {
    color: var(--pm-color-text-muted);
    font-size: 20rpx;
  }

  &__loading {
    margin-top: var(--pm-section-title-gap);
  }

  &__login,
  &__error {
    margin-top: var(--pm-section-title-gap);
    padding: var(--pm-space-4);
    border-radius: var(--pm-radius-md);
  }

  &__login {
    display: flex;
    align-items: center;
    gap: var(--pm-space-2);
    background: var(--pm-color-secondary-soft);

    &--pressed {
      opacity: 0.72;
    }
  }

  &__brand {
    display: flex;
    width: 112rpx;
    height: 64rpx;
    align-items: center;
    justify-content: center;
    flex: 0 0 auto;
  }

  &__login-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 4rpx;
  }

  &__login-title {
    color: var(--pm-color-text);
    font-size: 24rpx;
    font-weight: 650;
    line-height: 1.35;
  }

  &__login-description {
    color: var(--pm-color-secondary-strong);
    font-size: 22rpx;
    line-height: 1.5;
  }

  &__error {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-3);
    color: var(--pm-color-danger);
    background: var(--pm-color-danger-soft);
  }

  &__error-copy {
    display: flex;
    min-width: 0;
    align-items: flex-start;
    gap: var(--pm-space-2);
    font-size: var(--pm-font-size-caption);
    line-height: 1.6;
  }

  &__scroll {
    width: 100%;
    margin-top: var(--pm-section-title-gap);
    scroll-snap-type: x mandatory;
    white-space: nowrap;
  }

  &__track {
    display: inline-flex;
    align-items: stretch;
    gap: var(--pm-space-3);
    padding-right: var(--pm-page-gutter);
    scroll-snap-type: x mandatory;
  }
}

@import '../pet-card.scss';
</style>
