<template>
  <view class="policy-page pm-page">
    <pm-navbar :title="navbarTitle" />

    <scroll-view
      class="policy-page__scroll"
      scroll-y
      :show-scrollbar="false"
      :style="{ height: contentHeight }"
    >
      <view
        v-if="policy"
        class="policy-page__content pm-container pm-animate-fade-in"
      >
        <rich-text class="policy-page__richtext" :nodes="policy.content" />
      </view>

      <view v-else class="policy-page__state pm-container">
        <pm-empty
          title="协议暂未收录"
          description="当前关键字没有对应的协议，请返回上一页重新进入。"
        >
          <pm-button
            variant="secondary"
            icon="arrow-left"
            :icon-rotate="180"
            @click="handleBack"
          >
            返回上一页
          </pm-button>
        </pm-empty>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import {
  POLICY_TYPES,
  findPolicyByKeyword,
} from '@/constants/policies'
import { useNavbar } from '@/composables/useNavbar'

const policy = ref(findPolicyByKeyword(POLICY_TYPES.PRIVACY))
const { totalHeight } = useNavbar()
const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)
const navbarTitle = computed(() => policy.value?.title || '协议说明')

function handleBack() {
  if (getCurrentPages().length > 1) {
    uni.$router.navigateBack()
    return
  }

  uni.$router.returnHome()
}

onLoad(options => {
  policy.value = findPolicyByKeyword(
    options?.type || options?.keyword || POLICY_TYPES.PRIVACY,
  )
})
</script>

<style lang="scss" scoped>
.policy-page {
  height: 100vh;
  overflow: hidden;

  &__content {
    padding-top: var(--pm-space-6);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }

  &__richtext {
    display: block;
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-body);
    line-height: var(--pm-line-height-body);
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  &__state {
    display: flex;
    min-height: 100%;
    align-items: center;
    justify-content: center;
    padding-top: var(--pm-space-8);
    padding-bottom: calc(var(--pm-space-8) + env(safe-area-inset-bottom));
  }
}
</style>
