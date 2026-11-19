import { isMockEnabled } from '@/mock/config'
import { mockFetchPetCategories } from '@/mock/modules/petCategories'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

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
    return request({
      url: '/pet-categories',
      method: 'GET',
      auth: false,
    }).then(unwrapApiResponse)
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
