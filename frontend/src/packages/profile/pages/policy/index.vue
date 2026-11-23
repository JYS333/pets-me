<template>
  <app-shell>
    <view class="policy-page pm-page">
      <pm-navbar :title="navbarTitle" />

      <scroll-view
        class="policy-page__scroll"
        scroll-y
        :show-scrollbar="false"
        :style="{ height: contentHeight }"
      >
        <view
          v-if="isLoading"
          class="policy-page__state pm-container policy-page__state--loading"
        >
          <pm-skeleton width="72%" height="44" :radius="12" />
          <pm-skeleton width="100%" height="260" :radius="20" />
          <pm-skeleton width="100%" height="180" :radius="20" />
        </view>

        <view
          v-else-if="policy"
          class="policy-page__content pm-container pm-animate-fade-in"
        >
          <rich-text class="policy-page__richtext" :nodes="policy.content" />
        </view>

        <view v-else class="policy-page__state pm-container">
          <pm-empty
            :title="errorMessage ? '协议加载失败' : '协议暂未收录'"
            :description="errorMessage
              || '当前关键字没有对应的协议，请返回上一页重新进入。'"
          >
            <pm-button
              v-if="errorMessage"
              variant="ghost"
              icon="retry"
              @click="loadPolicy"
            >
              重新加载
            </pm-button>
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
  </app-shell>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { POLICY_TYPES } from '@/constants/policies'
import { useNavbar } from '@/composables/useNavbar'
import { fetchPolicyDetail } from '@/service/policy'

const policy = ref(null)
const requestedKeyword = ref(POLICY_TYPES.PRIVACY)
const isLoading = ref(true)
const errorMessage = ref('')
const { totalHeight } = useNavbar()
const contentHeight = computed(
  () => `calc(100vh - ${totalHeight}rpx)`,
)
const navbarTitle = computed(() => policy.value?.title || '协议说明')

async function loadPolicy() {
  isLoading.value = true
  errorMessage.value = ''

  try {
    policy.value = await fetchPolicyDetail(requestedKeyword.value)
  } catch (error) {
    policy.value = null
    if (
      error?.statusCode === 404
      || error?.code === 'POLICY_NOT_FOUND'
    ) {
      errorMessage.value = ''
      return
    }
    errorMessage.value =
      error?.message || '协议内容暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

function handleBack() {
  if (getCurrentPages().length > 1) {
    uni.$router.navigateBack()
    return
  }

  uni.$router.returnHome()
}

onLoad(options => {
  requestedKeyword.value =
    options?.keyword || options?.type || POLICY_TYPES.PRIVACY
  loadPolicy()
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

    &--loading {
      justify-content: flex-start;
      gap: var(--pm-space-4);
    }
  }
}
</style>
