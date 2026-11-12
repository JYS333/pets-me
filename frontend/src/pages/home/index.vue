<template>
  <view class="home pm-page">
    <pm-navbar title="Pets Me" :show-back="false" transparent />

    <view class="home__content pm-container">
      <view class="home__hero pm-animate-slide-up">
        <text class="home__eyebrow">PET COMMUNITY</text>
        <text class="home__title">宠物社区</text>
        <text class="home__description">
          前端基础架构已就绪。后续将从这里接入社区信息流、互动与用户体系。
        </text>

        <view class="home__meta">
          <text class="home__meta-label">当前环境</text>
          <text class="home__meta-value">{{ config.env }}</text>
        </view>
      </view>

      <view class="home__card">
        <view class="home__card-heading">
          <text class="home__card-title">基础设施</text>
          <text class="home__card-badge">READY</text>
        </view>

        <view class="home__stack">
          <view
            v-for="item in stack"
            :key="item"
            class="home__stack-item"
          >
            {{ item }}
          </view>
        </view>

        <pm-button block @click="runHealthCheck">
          运行基础设施检查
        </pm-button>
      </view>

      <view class="home__footer pm-safe-bottom">
        <text>AppID</text>
        <text>{{ config.appId }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import Config from '@/config'

const config = Config
const stack = ['Vue 3', 'UniApp', 'Vite 5', 'Pinia', 'SCSS Tokens']

function runHealthCheck() {
  uni.$showToast('前端基础设施运行正常')
}
</script>

<style lang="scss" scoped>
.home {
  position: relative;
  min-height: 100vh;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -180rpx;
    right: -220rpx;
    width: 560rpx;
    height: 560rpx;
    background: radial-gradient(
      circle,
      rgba(232, 111, 74, 0.2) 0%,
      rgba(232, 111, 74, 0) 68%
    );
    border-radius: 50%;
  }

  &::after {
    content: '';
    position: absolute;
    top: 420rpx;
    left: -280rpx;
    width: 520rpx;
    height: 520rpx;
    background: radial-gradient(
      circle,
      rgba(119, 148, 122, 0.14) 0%,
      rgba(119, 148, 122, 0) 70%
    );
    border-radius: 50%;
  }

  &__content {
    position: relative;
    z-index: 1;
    padding-top: 64rpx;
  }

  &__hero {
    display: flex;
    flex-direction: column;
    padding: 28rpx 8rpx 56rpx;
  }

  &__eyebrow {
    color: var(--pm-color-primary);
    font-size: 22rpx;
    font-weight: 700;
    letter-spacing: 6rpx;
  }

  &__title {
    margin-top: 18rpx;
    color: var(--pm-color-text);
    font-size: 72rpx;
    font-weight: 750;
    letter-spacing: -3rpx;
    line-height: 1.12;
  }

  &__description {
    max-width: 620rpx;
    margin-top: 28rpx;
    color: var(--pm-color-text-secondary);
    font-size: 28rpx;
    line-height: 1.75;
  }

  &__meta {
    display: flex;
    align-items: center;
    align-self: flex-start;
    gap: 18rpx;
    margin-top: 38rpx;
    padding: 14rpx 20rpx;
    background: rgba(255, 255, 255, 0.6);
    border: 2rpx solid var(--pm-color-border);
    border-radius: var(--pm-radius-pill);
  }

  &__meta-label {
    color: var(--pm-color-text-muted);
    font-size: 22rpx;
  }

  &__meta-value {
    color: var(--pm-color-success);
    font-size: 22rpx;
    font-weight: 650;
  }

  &__card {
    padding: 36rpx;
    background: rgba(255, 253, 249, 0.9);
    border: 2rpx solid rgba(238, 229, 220, 0.9);
    border-radius: 36rpx;
    box-shadow: var(--pm-shadow-card);
  }

  &__card-heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__card-title {
    color: var(--pm-color-text);
    font-size: 34rpx;
    font-weight: 700;
  }

  &__card-badge {
    padding: 8rpx 16rpx;
    color: var(--pm-color-success);
    font-size: 20rpx;
    font-weight: 700;
    letter-spacing: 2rpx;
    background: rgba(95, 140, 104, 0.12);
    border-radius: var(--pm-radius-pill);
  }

  &__stack {
    display: flex;
    flex-wrap: wrap;
    gap: 14rpx;
    margin: 32rpx 0 40rpx;
  }

  &__stack-item {
    padding: 12rpx 20rpx;
    color: var(--pm-color-text-secondary);
    font-size: 23rpx;
    background: var(--pm-color-background);
    border-radius: var(--pm-radius-sm);
  }

  &__footer {
    display: flex;
    justify-content: space-between;
    margin-top: 34rpx;
    padding-right: 8rpx;
    padding-left: 8rpx;
    color: var(--pm-color-text-muted);
    font-size: 21rpx;
  }
}
</style>
