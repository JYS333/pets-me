import { isMockEnabled } from '@/mock/config'
import { mockFetchPetCategories } from '@/mock/modules/petCategories'

let categoryTreeCache = null
let categoryRequest = null

function normalizeCategoryTree(tree) {
  return (tree || [])
    .filter(firstLevel => firstLevel.enabled !== false)
    .map(firstLevel => ({
      ...firstLevel,
      level: 1,
      children: (firstLevel.children || [])
        .filter(secondLevel => secondLevel.enabled !== false)
        .map(secondLevel => ({
          ...secondLevel,
          level: 2,
          parentId: secondLevel.parentId || firstLevel.id,
          aliases: secondLevel.aliases || [],
        })),
    }))
    .filter(firstLevel => firstLevel.children.length)
}

function getCategoryLoader() {
  if (!isMockEnabled('pet.categories')) {
    // 正式接口契约确认前不猜测地址和字段，避免页面误用虚构契约。
    return Promise.reject(
      new Error('宠物分类正式接口尚未接入'),
    )
  }
  return mockFetchPetCategories()
}

export async function fetchPetCategories({ force = false } = {}) {
  if (!force && categoryTreeCache) return categoryTreeCache
  if (!force && categoryRequest) return categoryRequest

  categoryRequest = getCategoryLoader()
    .then(tree => {
      categoryTreeCache = normalizeCategoryTree(tree)
      return categoryTreeCache
    })
    .finally(() => {
      categoryRequest = null
    })

  return categoryRequest
}

export function clearPetCategoryCache() {
  categoryTreeCache = null
  categoryRequest = null
}

export function createFirstLevelCategoryOptions(tree) {
  return [
    { label: '全部', value: 'all' },
    ...(tree || []).map(category => ({
      label: category.name,
      value: category.id,
    })),
  ]
}

export function findSecondLevelCategory(tree, categoryId) {
  for (const firstLevel of tree || []) {
    const secondLevel = firstLevel.children.find(
      item => item.id === categoryId,
    )
    if (secondLevel) {
      return {
        ...secondLevel,
        firstLevel: {
          id: firstLevel.id,
          code: firstLevel.code || firstLevel.id,
          name: firstLevel.name,
        },
      }
    }
  }
  return null
}

export function isMbtiSupportedCategory(category) {
  return ['cat', 'dog'].includes(
    category?.firstLevel?.code || category?.firstLevel?.id,
  )
}
