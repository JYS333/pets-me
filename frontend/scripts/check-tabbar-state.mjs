import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { createRequire } from 'node:module'

const require = createRequire(import.meta.url)
const managerPath = require.resolve('../src/custom-tab-bar/manager.js')
const tabsPath = require.resolve('../src/custom-tab-bar/tabs.js')
const tabbarManager = require(managerPath)
const {
  TAB_LIST,
  getTabIndexByPagePath,
} = require(tabsPath)
const pagesConfig = JSON.parse(
  readFileSync(new URL('../src/pages.json', import.meta.url), 'utf8'),
)

assert.deepEqual(
  TAB_LIST.map(item => item.pagePath),
  pagesConfig.tabBar.list.map(item => item.pagePath),
)

TAB_LIST.forEach(item => {
  const pageSource = readFileSync(
    new URL(`../src/${item.pagePath}.vue`, import.meta.url),
    'utf8',
  )
  const bridgeSources = [pageSource]

  if (item.pagePath === 'pages/community/index') {
    bridgeSources.push(
      readFileSync(
        new URL('../src/pages/community/useCommunityFeed.js', import.meta.url),
        'utf8',
      ),
    )
  }

  assert.ok(
    bridgeSources.some(source => /useTabbar\(\)/.test(source)),
    `${item.pagePath} 必须通过 useTabbar() 同步选中态`,
  )
})

assert.equal(getTabIndexByPagePath('pages/community/index'), 0)
assert.equal(getTabIndexByPagePath('/pages/mine/index?from=edit'), 1)
assert.equal(getTabIndexByPagePath('/packages/profile/pages/edit/index'), -1)
assert.equal(getTabIndexByPagePath(''), -1)

assert.deepEqual(tabbarManager.getSnapshot(), {
  selectedIndex: null,
  pendingSwitch: null,
})

assert.equal(tabbarManager.beginSwitch(0, 1), true)
assert.deepEqual(tabbarManager.getSnapshot(), {
  selectedIndex: 1,
  pendingSwitch: {
    fromIndex: 0,
    toIndex: 1,
  },
})
assert.equal(tabbarManager.beginSwitch(0, 1), false)

// 切换过程中迟到的起点页面回调不能把目标态翻回旧页面。
assert.equal(tabbarManager.reconcileRoute(0), null)
assert.equal(tabbarManager.getSnapshot().selectedIndex, 1)
assert.deepEqual(tabbarManager.reconcileRoute(1), {
  selectedIndex: 1,
  transition: {
    fromIndex: 0,
    toIndex: 1,
  },
})
assert.equal(tabbarManager.getSnapshot().pendingSwitch, null)

// 后续页面栈变化仍以实际 Tab 路由为准。
assert.deepEqual(tabbarManager.reconcileRoute(0), {
  selectedIndex: 0,
  transition: null,
})

// 进入不存在的页面时无法解析 Tab，不能覆盖最后一次有效选中态。
tabbarManager.reconcileRoute(1)
assert.equal(tabbarManager.reconcileRoute(-1), null)
assert.equal(tabbarManager.getSnapshot().selectedIndex, 1)
assert.deepEqual(tabbarManager.reconcileRoute(0), {
  selectedIndex: 0,
  transition: null,
})

// 原生切换失败时恢复起点，并允许下一次切换继续。
assert.equal(tabbarManager.beginSwitch(0, 1), true)
assert.equal(tabbarManager.cancelSwitch(1), true)
assert.deepEqual(tabbarManager.getSnapshot(), {
  selectedIndex: 0,
  pendingSwitch: null,
})
assert.equal(tabbarManager.cancelSwitch(1), false)
assert.equal(tabbarManager.reconcileRoute(-1), null)

console.log('TabBar state checks passed.')
