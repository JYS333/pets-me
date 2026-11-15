const layoutDefinitions = [
  ['3-a', '主角与日常', 3, [4, 3], ['a a b', 'a a c']],
  ['3-b', '向上生长', 3, [3, 4], ['a a', 'b c', 'b c']],
  ['3-c', '电影片段', 3, [16, 9], ['a b c c', 'a b c c']],
  ['4-a', '四方日记', 4, [1, 1], ['a b', 'c d']],
  ['4-b', '偏爱主角', 4, [1, 1], ['a a b', 'a a c', 'd d d']],
  ['4-c', '窗边一刻', 4, [1, 1], ['a a b b', 'a a b b', 'c d d d', 'c d d d']],
  ['4-d', '一大两小', 4, [1, 1], ['a a a b', 'a a a b', 'c c d d', 'c c d d']],
  ['6-a', '六幕生活', 6, [3, 4], ['a a b', 'c d b', 'e f f']],
  ['6-b', '午后光影', 6, [4, 3], ['a a b c', 'a a d d', 'e e f f']],
  ['6-c', '慢慢长日', 6, [2, 3], ['a b', 'a c', 'd e', 'f f']],
  ['8-a', '八片温柔', 8, [4, 5], ['a a b c', 'a a d d', 'e f g g', 'e h g g']],
  ['8-b', '一起行旅', 8, [5, 4], ['a a b c', 'd e f f', 'g g h h']],
  ['8-c', '长长的故事', 8, [2, 3], ['a a b', 'a a c', 'd e f', 'g g f', 'h h h']],
  ['9-a', '九格经典', 9, [1, 1], ['a b c', 'd e f', 'g h i']],
  ['9-b', '大小有致', 9, [1, 1], ['a a b c', 'a a d e', 'f g h h', 'i g h h']],
  ['9-c', '随心漫游', 9, [1, 1], ['a b c c', 'd e c c', 'f g h h', 'i g h h']],
  ['9-d', '横竖成趣', 9, [1, 1], ['a a b c', 'd e b f', 'g g h f', 'g g i i']],
]

export const PET_WALL_LAYOUTS = Object.freeze(
  layoutDefinitions.map(([id, name, count, ratio, rows]) => ({
    id,
    name,
    count,
    ratio,
    rows,
    columns: rows[0].split(' ').length,
    rowCount: rows.length,
  })),
)

export const PET_WALL_COUNTS = Object.freeze([3, 4, 6, 8, 9])
export const PET_WALL_GAP = 3

export function getPetWallLayout(layoutId) {
  return (
    PET_WALL_LAYOUTS.find(layout => layout.id === layoutId) ||
    PET_WALL_LAYOUTS[0]
  )
}

export function getLayoutsByCount(count) {
  return PET_WALL_LAYOUTS.filter(layout => layout.count === count)
}

/**
 * 将模板中的重复字母合并为单个照片窗口，并返回 CSS Grid 位置。
 */
export function buildLayoutCells(layout) {
  const bounds = new Map()

  layout.rows.forEach((row, rowIndex) => {
    row.split(' ').forEach((area, columnIndex) => {
      const current = bounds.get(area)
      if (!current) {
        bounds.set(area, {
          area,
          columnStart: columnIndex,
          columnEnd: columnIndex,
          rowStart: rowIndex,
          rowEnd: rowIndex,
        })
        return
      }
      current.columnStart = Math.min(current.columnStart, columnIndex)
      current.columnEnd = Math.max(current.columnEnd, columnIndex)
      current.rowStart = Math.min(current.rowStart, rowIndex)
      current.rowEnd = Math.max(current.rowEnd, rowIndex)
    })
  })

  return [...bounds.values()]
    .sort((left, right) => left.area.localeCompare(right.area))
    .map(cell => ({
      area: cell.area,
      index: cell.area.charCodeAt(0) - 97,
      column: cell.columnStart + 1,
      columnSpan: cell.columnEnd - cell.columnStart + 1,
      row: cell.rowStart + 1,
      rowSpan: cell.rowEnd - cell.rowStart + 1,
    }))
}

export function createDefaultWall(photos = []) {
  const count = PET_WALL_COUNTS.find(item => item >= photos.length) || 3
  const layout = getLayoutsByCount(count)[0]
  const photoIds = photos.slice(0, count).map(photo => photo.id)

  return {
    layoutId: layout.id,
    mode: 'multi',
    photoIds,
    singlePhotoId: photoIds[0] || '',
    gap: PET_WALL_GAP,
  }
}
