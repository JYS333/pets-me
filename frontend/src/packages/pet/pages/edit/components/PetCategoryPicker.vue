<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    title="选择宠物分类"
    :safe-area="true"
    panel-height="60vh"
    max-height="60vh"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <view class="category-picker">
      <pm-search-bar
        v-model="query"
        class="category-picker__search"
        placeholder="搜索二级分类或别名，例如泰迪、大橘"
        aria-label="搜索宠物分类"
      />

      <template v-if="query.trim()">
        <scroll-view
          class="category-picker__results"
          scroll-y
          :show-scrollbar="false"
        >
          <view class="category-picker__content">
            <view
              v-for="group in searchGroups"
              :key="group.id"
              class="category-picker__group"
            >
              <text class="category-picker__group-title">{{ group.name }}</text>
              <view class="category-picker__grid">
                <view
                  v-for="category in group.children"
                  :key="category.id"
                  class="category-picker__option"
                  :class="{
                    'category-picker__option--active': selectedId === category.id,
                  }"
                  aria-role="radio"
                  :aria-checked="selectedId === category.id"
                  @tap="selectCategory(category)"
                >
                  {{ category.name }}
                </view>
              </view>
            </view>

            <pm-empty
              v-if="!searchGroups.length"
              compact
              title="没有找到这个分类"
              description="换个名称或别名试试。"
            />
          </view>
        </scroll-view>
      </template>

      <template v-else>
        <pm-tabs
          v-model="activeFirstLevelId"
          class="category-picker__tabs"
          :items="firstLevelTabs"
        />
        <scroll-view
          class="category-picker__results"
          scroll-y
          :show-scrollbar="false"
        >
          <view class="category-picker__grid">
            <view
              v-for="category in activeCategories"
              :key="category.id"
              class="category-picker__option"
              :class="{
                'category-picker__option--active': selectedId === category.id,
              }"
              aria-role="radio"
              :aria-checked="selectedId === category.id"
              @tap="selectCategory(category)"
            >
              {{ category.name }}
            </view>
          </view>
        </scroll-view>
      </template>
    </view>
  </pm-popup>
</template>

<script setup>
import {
  computed,
  ref,
  watch,
} from 'vue'

const props = defineProps({
  modelValue: Boolean,
  tree: {
    type: Array,
    default: () => [],
  },
  selectedId: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'select'])
const query = ref('')
const activeFirstLevelId = ref('')

const firstLevelTabs = computed(() =>
  props.tree.map(category => ({
    label: category.name,
    value: category.id,
  })),
)
const activeCategories = computed(
  () =>
    props.tree.find(category => category.id === activeFirstLevelId.value)
      ?.children || [],
)
const searchGroups = computed(() => {
  const keyword = query.value.trim().toLocaleLowerCase()
  if (!keyword) return []

  return props.tree
    .map(category => ({
      ...category,
      children: category.children.filter(item =>
        [item.name, ...(item.aliases || [])].some(value =>
          value.toLocaleLowerCase().includes(keyword),
        ),
      ),
    }))
    .filter(category => category.children.length)
})

function syncActiveCategory() {
  const selectedGroup = props.tree.find(category =>
    category.children.some(item => item.id === props.selectedId),
  )
  activeFirstLevelId.value =
    selectedGroup?.id ||
    props.tree[0]?.id ||
    ''
}

function selectCategory(category) {
  emit('select', category)
  emit('update:modelValue', false)
}

watch(
  () => [props.modelValue, props.selectedId, props.tree],
  () => {
    if (!props.modelValue) return
    query.value = ''
    syncActiveCategory()
  },
  { deep: true, immediate: true },
)
</script>

<style lang="scss" scoped>
.category-picker {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  gap: var(--pm-space-4);
  padding-top: var(--pm-space-2);
  box-sizing: border-box;

  &__search,
  &__tabs {
    flex: 0 0 auto;
  }

  &__results {
    height: 0;
    min-height: 0;
    padding-bottom: var(--pm-space-4);
    flex: 1;
    box-sizing: border-box;
  }

  &__content {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-4);
  }

  &__group {
    display: flex;
    flex-direction: column;
    gap: var(--pm-space-2);
  }

  &__group-title {
    color: var(--pm-color-text);
    font-size: var(--pm-font-size-title);
    font-weight: 680;
  }

  &__grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--pm-space-2);

  }

  &__option {
    display: flex;
    min-height: 84rpx;
    align-items: center;
    justify-content: center;
    padding: var(--pm-space-2) var(--pm-space-3);
    color: var(--pm-color-text-secondary);
    font-size: var(--pm-font-size-caption);
    line-height: 1.45;
    text-align: center;
    background: var(--pm-color-surface-muted);
    border-radius: var(--pm-radius-md);

    &--active {
      color: var(--pm-color-secondary-strong);
      background: var(--pm-color-secondary-soft);
      font-weight: 680;
    }
  }
}
</style>
