import assert from 'node:assert/strict'
import { buildMixedFeedLayout } from '../src/components/business/virtual-feed/layout.js'

const items = [
  { id: 'a', span: 1, imageWidth: 3, imageHeight: 4, contentHeight: 100 },
  { id: 'b', span: 1, imageWidth: 3, imageHeight: 4, contentHeight: 100 },
  { id: 'c', span: 1, imageWidth: 3, imageHeight: 4, contentHeight: 100 },
  { id: 'vote', span: 2, layoutHeight: 300 },
  { id: 'd', span: 1, layoutHeight: 200 },
]

const result = buildMixedFeedLayout(items, {
  viewWidth: 700,
  columnGap: 20,
  rowGap: 20,
  singleContentHeight: 100,
})

assert.equal(result.items[0].width, 340)
assert.equal(result.items[0].height, 554)
assert.equal(result.items[0].x, 0)
assert.equal(result.items[1].x, 360)
assert.equal(result.items[2].x, 0)
assert.equal(result.items[2].y, 574)
assert.equal(result.items[3].x, 0)
assert.equal(result.items[3].width, 700)
assert.equal(result.items[3].y, 1148)
assert.equal(result.items[4].y, 1468)
assert.equal(result.totalHeight, 1668)

const reactiveItem = {
  id: 'reactive',
  imageWidth: 1,
  imageHeight: 1,
  contentHeight: 100,
}
const gridResult = buildMixedFeedLayout([reactiveItem], {
  viewWidth: 700,
  defaultSpan: 1,
})
assert.equal(gridResult.items[0].span, 1)
assert.equal(gridResult.items[0].item, reactiveItem)

console.log('mixed feed layout OK')
