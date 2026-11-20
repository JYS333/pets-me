import { createFirstLevelCategoryOptions } from '@/service/petCategory'

export const COMMUNITY_SORT_OPTIONS = Object.freeze([
  { label: '推荐', value: 'recommended' },
  { label: '最新', value: 'latest' },
  { label: '最热', value: 'hot' },
])

/**
 * 创建社区筛选面板分组。
 * @param {Array} categoryTree 一级、二级宠物分类树
 * @returns {Array} 筛选面板分组
 */
export function createCommunityFilterGroups(categoryTree) {
  return [
    {
      key: 'category',
      label: '一级分类',
      options: createFirstLevelCategoryOptions(categoryTree),
    },
    {
      key: 'sort',
      label: '排序方式',
      options: COMMUNITY_SORT_OPTIONS,
    },
  ]
}

/**
 * 判断当前内容流是否包含非默认筛选条件。
 * @param {{ category: string, sort: string }} selection 当前筛选值
 * @returns {boolean} 是否存在激活筛选
 */
export function hasCommunityFilter(selection) {
  return selection.category !== 'all' || selection.sort !== 'recommended'
}

/**
 * 将当前分类和排序组合成筛选入口文案。
 * @param {Array} groups 筛选面板分组
 * @param {{ category: string, sort: string }} value 当前筛选值
 * @returns {string} 默认“筛选”或“分类·排序方式”
 */
export function getCommunityFilterLabel(groups, value) {
  if (!hasCommunityFilter(value)) return '筛选'

  const categoryLabel = findOptionLabel(groups, 'category', value.category, '全部')
  const sortLabel = findOptionLabel(groups, 'sort', value.sort, '推荐')
  return `${categoryLabel}·${sortLabel}`
}

function findOptionLabel(groups, groupKey, value, fallback) {
  return groups
    .find(group => group.key === groupKey)
    ?.options.find(option => option.value === value)
    ?.label || fallback
}
