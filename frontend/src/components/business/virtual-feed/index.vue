<template>
  <scroll-view
    class="virtual-feed__viewport"
    scroll-y
    enable-back-to-top
    :style="{ height: viewportStyle }"
    :lower-threshold="240"
    :scroll-into-view="scrollIntoView"
    :refresher-enabled="refresherEnabled"
    :refresher-triggered="refreshing"
    @scroll="handleScroll"
    @scrolltolower="emit('load-more')"
    @refresherrefresh="emit('refresh')"
  >
    <view :id="topAnchorId" />
    <view
      class="virtual-feed__space"
      :style="{ height: `${layout.totalHeight * layoutScale}px` }"
    >
      <view
        v-for="entry in visibleItems"
        :key="entry.item[keyField]"
        class="virtual-feed__item"
        :style="getItemStyle(entry)"
      >
        <slot
          name="item"
          :item="entry.item"
          :index="entry.index"
          :span="entry.span"
        />
      </view>
    </view>
    <slot name="footer" />
  </scroll-view>
</template>

<script setup>
import {
  computed,
  getCurrentInstance,
  nextTick,
  onBeforeUnmount,
  onMounted,
  ref,
} from 'vue'
import { buildMixedFeedLayout } from './layout.js'

const props = defineProps({
  items: {
    type: Array,
    default: () => [],
  },
  keyField: {
    type: String,
    default: 'id',
  },
  height: {
    type: [String, Number],
    default: '100vh',
  },
  columnGap: {
    type: Number,
    default: 16,
  },
  rowGap: {
    type: Number,
    default: 16,
  },
  singleContentHeight: {
    type: Number,
    default: 180,
  },
  layoutMode: {
    type: String,
    default: 'mixed',
  },
  overscan: {
    type: Number,
    default: 600,
  },
  refreshing: {
    type: Boolean,
    default: false,
  },
  refresherEnabled: {
    type: Boolean,
    default: true,
  },
})

const emit = defineEmits(['load-more', 'refresh', 'scroll'])
const instance = getCurrentInstance()
const viewWidth = ref(0)
const viewWidthPx = ref(0)
const viewHeight = ref(0)
const scrollTop = ref(0)
const scrollIntoView = ref('')
const topAnchorId = `virtual-feed-top-${instance.uid}`
let scrollTimer = null

const viewportStyle = computed(() =>
  typeof props.height === 'number' ? `${props.height}rpx` : props.height,
)

const layout = computed(() =>
  buildMixedFeedLayout(getLayoutItems(), {
    viewWidth: viewWidth.value,
    columnGap: props.columnGap,
    rowGap: props.rowGap,
    singleContentHeight: props.singleContentHeight,
  }),
)
const layoutScale = computed(() =>
  viewWidth.value ? viewWidthPx.value / viewWidth.value : 1,
)

const visibleItems = computed(() => {
  if (!viewHeight.value) return layout.value.items

  const viewportStart = scrollTop.value - props.overscan
  const viewportEnd =
    scrollTop.value + viewHeight.value + props.overscan

  return layout.value.items.filter(
    entry =>
      entry.y + entry.height >= viewportStart &&
      entry.y <= viewportEnd,
  )
})

function getWindowWidth() {
  if (uni.getWindowInfo) return uni.getWindowInfo().windowWidth
  return uni.getSystemInfoSync().windowWidth
}

function pxToRpx(value) {
  const windowWidth = getWindowWidth()
  return windowWidth ? (Number(value) * 750) / windowWidth : Number(value)
}

function getItemStyle(entry) {
  return {
    width: `${entry.width * layoutScale.value}px`,
    height: `${entry.height * layoutScale.value}px`,
    transform: `translate3d(${entry.x * layoutScale.value}px, ${entry.y * layoutScale.value}px, 0)`,
  }
}

function getLayoutItems() {
  if (props.layoutMode === 'grid') {
    return props.items.map(item => ({ ...item, span: 1 }))
  }
  if (props.layoutMode === 'list') {
    return props.items.map(item => ({ ...item, span: 2 }))
  }
  return props.items
}

async function initViewport() {
  await nextTick()
  const rect = await uni.$queryDomRect(
    '.virtual-feed__viewport',
    instance,
  )

  if (!rect) return
  viewWidthPx.value = rect.width
  viewWidth.value = pxToRpx(rect.width)
  viewHeight.value = pxToRpx(rect.height)
}

function handleScroll(event) {
  clearTimeout(scrollTimer)
  scrollTimer = setTimeout(() => {
    scrollTop.value = pxToRpx(event.detail.scrollTop)
    emit('scroll', event)
  }, 16)
}

function scrollToTop() {
  scrollTop.value = 0
  scrollIntoView.value = ''
  nextTick(() => {
    scrollIntoView.value = topAnchorId
  })
}

onMounted(initViewport)

onBeforeUnmount(() => {
  clearTimeout(scrollTimer)
})

defineExpose({
  initViewport,
  scrollToTop,
})
</script>

<style lang="scss" scoped>
.virtual-feed {
  &__viewport {
    width: 100%;
    overflow: hidden;
  }

  &__space {
    position: relative;
    width: 100%;
  }

  &__item {
    position: absolute;
    top: 0;
    left: 0;
    will-change: transform;
  }
}
</style>
