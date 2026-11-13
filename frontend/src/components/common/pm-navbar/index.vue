<template>
  <view :style="{ height: `${totalHeight}px` }">
    <view
      class="pm-navbar"
      :class="{
        'pm-navbar--transparent': transparent,
        'pm-navbar--start': align === 'start',
      }"
      :style="{
        paddingTop: `${statusBarHeight}px`,
      }"
    >
      <view
        class="pm-navbar__content"
        :class="`pm-navbar__content--${align}`"
        :style="{ height: `${navigationHeight}px` }"
      >
        <view
          class="pm-navbar__side"
          :class="{ 'pm-navbar__side--hidden': align === 'start' && !showBack && !$slots.left }"
        >
          <slot name="left">
            <view
              v-if="showBack"
              class="pm-navbar__back"
              aria-role="button"
              aria-label="返回"
              hover-class="pm-navbar__back--pressed"
              @tap="handleBack"
            >
              <pm-icon name="arrow-left" :size="28" />
            </view>
          </slot>
        </view>
        <view class="pm-navbar__title-wrap">
          <slot name="title">
            <text class="pm-navbar__title">{{ title }}</text>
          </slot>
        </view>
        <view
          class="pm-navbar__side pm-navbar__side--right"
          :style="{ paddingRight: `${rightInset}px` }"
        >
          <slot name="right" />
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { DEFAULT_HOME_PAGE } from '@/constants'
import { useNavbar } from '@/composables/useNavbar'

const props = defineProps({
  title: {
    type: String,
    default: '',
  },
  showBack: {
    type: Boolean,
    default: true,
  },
  fallbackUrl: {
    type: String,
    default: DEFAULT_HOME_PAGE,
  },
  transparent: {
    type: Boolean,
    default: false,
  },
  align: {
    type: String,
    default: 'start',
  },
  interceptBack: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['back'])

const {
  statusBarHeight,
  navigationHeight,
  rightInset,
  totalHeight,
} = useNavbar()

function handleBack() {
  if (props.interceptBack) {
    emit('back')
    return
  }

  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.$router.navigateBack()
    return
  }

  uni.$router.reLaunch({ url: props.fallbackUrl })
}
</script>

<style lang="scss" scoped>
.pm-navbar {
  position: fixed;
  top: 0;
  right: 0;
  left: 0;
  z-index: 100;
  color: var(--pm-color-text);
  background: var(--pm-color-background);

  &--transparent {
    background: transparent;
  }

  &__content {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-1);
    padding: 0 20rpx;
  }

  &__side {
    display: flex;
    align-items: center;
    width: 112rpx;

    &--right {
      width: auto;
      justify-content: flex-end;
    }

    &--hidden {
      width: 0;
    }
  }

  &__back {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 88rpx;
    height: 88rpx;
    color: var(--pm-color-text);
    background: transparent;

    &--pressed {
      opacity: 0.55;
    }
  }

  &__title-wrap {
    position: absolute;
    left: 50%;
    max-width: 380rpx;
    transform: translateX(-50%);
  }

  &__title {
    display: block;
    overflow: hidden;
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    line-height: 1.25;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__content--start {
    justify-content: flex-start;
    gap: var(--pm-space-1);
  }

  &__content--start &__title-wrap {
    position: static;
    max-width: 420rpx;
    flex: 1;
    transform: none;
  }
}
</style>
