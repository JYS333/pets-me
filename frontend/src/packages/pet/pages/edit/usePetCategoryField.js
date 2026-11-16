import {
  computed,
  ref,
} from 'vue'
import { findSecondLevelCategory } from '@/service/petCategory'

export function usePetCategoryField(form) {
  const categoryTree = ref([])
  const isCategoryVisible = ref(false)
  const categoryError = ref('')

  const selectedCategory = computed(() =>
    findSecondLevelCategory(categoryTree.value, form.categoryId),
  )
  const categoryLabel = computed(
    () => selectedCategory.value?.name || '请选择二级分类',
  )

  function setCategoryTree(tree) {
    categoryTree.value = tree
  }

  function selectCategory(category) {
    form.categoryId = category.id
    categoryError.value = ''
  }

  function validateCategory() {
    categoryError.value = form.categoryId
      ? ''
      : '请选择它的二级分类。'
    return !categoryError.value
  }

  return {
    categoryTree,
    isCategoryVisible,
    categoryError,
    selectedCategory,
    categoryLabel,
    setCategoryTree,
    selectCategory,
    validateCategory,
  }
}
