<template>
  <view class="settings-list">
    <view v-if="isLoading" class="policy-links__loading">
      <pm-skeleton width="100%" height="88" :radius="24" />
      <pm-skeleton width="100%" height="88" :radius="24" />
    </view>

    <view v-else-if="errorMessage" class="policy-links__state">
      <pm-empty
        compact
        title="协议列表加载失败"
        :description="errorMessage"
      >
        <pm-button
          size="compact"
          variant="ghost"
          icon="retry"
          @click="loadPolicies"
        >
          重新加载
        </pm-button>
      </pm-empty>
    </view>

    <view v-else-if="!policies.length" class="policy-links__state">
      <pm-empty
        compact
        title="暂无协议"
        description="管理后台发布协议后会显示在这里。"
      />
    </view>

    <settings-row
      v-for="policy in policies"
      :key="policy.keyword"
      :icon="policyIcon(policy.keyword)"
      :title="policy.title"
      :label="`查看${policy.title}`"
      @select="openPolicy(policy)"
    />
  </view>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import SettingsRow from './SettingsRow.vue'
import {
  POLICY_TYPES,
  createPolicyUrl,
} from '@/constants/policies'
import { fetchPolicies } from '@/service/policy'

const POLICY_ICON_NAMES = Object.freeze({
  [POLICY_TYPES.PRIVACY]: 'guard',
  [POLICY_TYPES.COMMUNITY_GUIDELINES]: 'member',
  [POLICY_TYPES.DISCLAIMER]: 'alert-circle',
})

const policies = ref([])
const isLoading = ref(true)
const errorMessage = ref('')

function policyIcon(keyword) {
  return POLICY_ICON_NAMES[keyword] || 'tips'
}

async function loadPolicies() {
  isLoading.value = true
  errorMessage.value = ''

  try {
    policies.value = await fetchPolicies()
  } catch (error) {
    policies.value = []
    errorMessage.value =
      error?.message || '协议列表暂时没有加载出来。'
  } finally {
    isLoading.value = false
  }
}

function openPolicy(policy) {
  uni.$router.navigateTo({
    url: createPolicyUrl(policy.keyword),
  })
}

onMounted(loadPolicies)
</script>

<style lang="scss" scoped>
.settings-list {
  margin-top: var(--pm-section-title-gap);
}

.policy-links {
  &__loading {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-3);
  }

  &__state {
    padding-top: var(--pm-space-3);
  }
}
</style>
