<template>
  <view class="settings-list">
    <settings-row
      v-for="policy in POLICY_DOCUMENTS"
      :key="policy.type"
      :icon="POLICY_ICON_NAMES[policy.type]"
      :title="policy.title"
      :label="`查看${policy.title}`"
      @select="openPolicy(policy)"
    />
  </view>
</template>

<script setup>
import SettingsRow from './SettingsRow.vue'
import {
  POLICY_DOCUMENTS,
  POLICY_TYPES,
  createPolicyUrl,
} from '@/constants/policies'

const POLICY_ICON_NAMES = Object.freeze({
  [POLICY_TYPES.PRIVACY]: 'guard',
  [POLICY_TYPES.COMMUNITY_GUIDELINES]: 'member',
  [POLICY_TYPES.DISCLAIMER]: 'alert-circle',
})

function openPolicy(policy) {
  uni.$router.navigateTo({
    url: createPolicyUrl(policy.type),
  })
}
</script>

<style lang="scss" scoped>
.settings-list {
  margin-top: var(--pm-section-title-gap);
}
</style>
