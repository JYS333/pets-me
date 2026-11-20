function toPositiveNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) && number > 0 ? number : 0
}

/**
 * 计算双列与通栏卡片混排后的位置。
 * 所有尺寸均使用 rpx，返回结果不依赖 Vue 或小程序运行时。
 */
export function buildMixedFeedLayout(items, options = {}) {
  const {
    viewWidth = 0,
    columnGap = 16,
    rowGap = 16,
    singleContentHeight = 180,
    defaultImageRatio = 0.75,
    defaultWideHeight = 420,
    defaultSpan = 0,
  } = options

  const width = toPositiveNumber(viewWidth)
  if (!width) return { items: [], totalHeight: 0 }

  const gap = toPositiveNumber(columnGap)
  const verticalGap = toPositiveNumber(rowGap)
  const columnWidth = Math.max(0, (width - gap) / 2)
  const columnHeights = [0, 0]
  const positionedItems = []

  items.forEach((item, index) => {
    const forcedSpan = Number(defaultSpan)
    let span = Number(item.span) === 2 ? 2 : 1
    if (forcedSpan === 1 || forcedSpan === 2) {
      span = forcedSpan
    }
    const explicitHeight = toPositiveNumber(item.layoutHeight)
    const contentHeight =
      toPositiveNumber(item.contentHeight) ||
      toPositiveNumber(singleContentHeight)

    if (span === 2) {
      const offsetY = Math.max(...columnHeights)
      const itemHeight = explicitHeight || toPositiveNumber(defaultWideHeight)
      const nextHeight = offsetY + itemHeight + verticalGap

      positionedItems.push({
        item,
        index,
        span,
        x: 0,
        y: offsetY,
        width,
        height: itemHeight,
      })
      columnHeights[0] = nextHeight
      columnHeights[1] = nextHeight
      return
    }

    const columnIndex =
      columnHeights[0] <= columnHeights[1] ? 0 : 1
    const offsetY = columnHeights[columnIndex]
    const imageWidth = toPositiveNumber(item.imageWidth)
    const imageHeight = toPositiveNumber(item.imageHeight)
    const aspectRatio =
      imageWidth && imageHeight ? imageWidth / imageHeight : defaultImageRatio
    const imageDisplayHeight = aspectRatio
      ? Math.ceil(columnWidth / aspectRatio)
      : columnWidth
    const itemHeight = explicitHeight || imageDisplayHeight + contentHeight

    positionedItems.push({
      item,
      index,
      span,
      x: columnIndex * (columnWidth + gap),
      y: offsetY,
      width: columnWidth,
      height: itemHeight,
    })
    columnHeights[columnIndex] = offsetY + itemHeight + verticalGap
  })

  const contentHeight = Math.max(0, Math.max(...columnHeights) - verticalGap)
  return {
    items: positionedItems,
    totalHeight: contentHeight,
  }
}
