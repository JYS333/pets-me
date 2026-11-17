<template>
  <pm-popup
    :model-value="modelValue"
    mode="bottom"
    title="这是谁的日常"
    panel-height="45vh"
    max-height="45vh"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <scroll-view
      v-if="pets.length"
      class="post-pet-picker__scroll"
      scroll-x
      :show-scrollbar="false"
    >
      <view class="post-pet-picker__track">
        <view
          v-for="pet in pets"
          :key="pet.id"
          class="post-pet-card"
          :class="{ 'post-pet-card--selected': isSelected(pet.id) }"
          aria-role="checkbox"
          :aria-checked="isSelected(pet.id)"
          :aria-label="`${pet.name}，${genderLabel(pet.gender)}`"
          @tap="togglePet(pet.id)"
        >
          <view class="post-pet-card__cover">
            <pm-image
              :src="pet.avatarUrl"
              width="100%"
              height="100%"
              :radius="24"
              mode="aspectFill"
              :image-label="pet.name"
            />
            <view
              v-if="isSelected(pet.id)"
              class="post-pet-card__checked"
              aria-hidden="true"
            >
              <pm-icon name="checked-fill" :size="24" />
            </view>
          </view>
          <view class="post-pet-card__name-row">
            <text class="post-pet-card__name">{{ pet.name }}</text>
            <view class="post-pet-card__gender">
              <pm-icon
                :name="genderIcon(pet.gender)"
                :size="22"
                :color="genderColor(pet.gender)"
              />
              <text>{{ genderLabel(pet.gender) }}</text>
            </view>
          </view>
          <text class="post-pet-card__category">
            {{ pet.category?.name || '分类待补充' }}
          </text>
        </view>
      </view>
    </scroll-view>

    <pm-empty
      v-else
      compact
      title="还没有宠物伙伴"
      description="添加宠物后，就能把日常和它们关联起来。"
    />

    <template #footer>
      <view class="post-pet-picker__actions">
        <pm-button variant="ghost" block @click="confirmWithoutPet">
          不关联宠物
        </pm-button>
        <pm-button icon="checked" block @click="confirmSelection">
          完成
        </pm-button>
      </view>
    </template>
  </pm-popup>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  pets: {
    type: Array,
    default: () => [],
  },
  selectedIds: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['update:modelValue', 'confirm'])
const draftIds = ref([])

function isSelected(petId) {
  return draftIds.value.includes(petId)
}

function togglePet(petId) {
  draftIds.value = isSelected(petId)
    ? draftIds.value.filter(id => id !== petId)
    : [...draftIds.value, petId]
}

function confirmSelection() {
  emit('confirm', [...draftIds.value])
  emit('update:modelValue', false)
}

function confirmWithoutPet() {
  emit('confirm', [])
  emit('update:modelValue', false)
}

function genderIcon(gender) {
  if (gender === 'male') return 'pets-male'
  if (gender === 'female') return 'pets-female'
  return 'paw'
}

function genderLabel(gender) {
  if (gender === 'male') return '男孩'
  if (gender === 'female') return '女孩'
  return '未知'
}

function genderColor(gender) {
  if (gender === 'male') return 'var(--pm-color-male)'
  if (gender === 'female') return 'var(--pm-color-female)'
  return 'var(--pm-color-text-muted)'
}

watch(
  () => [props.modelValue, props.selectedIds],
  () => {
    if (props.modelValue) draftIds.value = [...props.selectedIds]
  },
  { deep: true, immediate: true },
)
</script>

<style lang="scss" scoped>
.post-pet-picker {
  &__scroll {
    width: 100%;
    white-space: nowrap;
  }

  &__track {
    display: inline-flex;
    gap: var(--pm-space-3);
    padding: var(--pm-space-2) var(--pm-space-1) var(--pm-space-6);
  }

  &__actions {
    display: grid;
    grid-template-columns: 220rpx minmax(0, 1fr);
    gap: var(--pm-space-2);
  }
}

.post-pet-card {
  display: inline-flex;
  width: 220rpx;
  padding: var(--pm-space-2);
  flex-direction: column;
  color: var(--pm-color-text);
  background: var(--pm-color-surface-muted);
  border-radius: var(--pm-radius-lg);
  white-space: normal;

  &--selected {
    background: var(--pm-color-secondary-soft);
  }

  &__cover {
    position: relative;
    width: 100%;
    aspect-ratio: 1;
    overflow: hidden;
    border-radius: var(--pm-radius-md);
  }

  &__checked {
    position: absolute;
    top: var(--pm-space-1);
    right: var(--pm-space-1);
    display: flex;
    width: 42rpx;
    height: 42rpx;
    align-items: center;
    justify-content: center;
    color: var(--pm-color-surface);
    background: var(--pm-color-secondary);
    border-radius: 50%;
  }

  &__name-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--pm-space-1);
    margin-top: var(--pm-space-2);
  }

  &__name {
    overflow: hidden;
    flex: 1;
    font-size: var(--pm-font-size-body);
    font-weight: 650;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__gender {
    display: inline-flex;
    align-items: center;
    flex: 0 0 auto;
    gap: 2rpx;
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
  }

  &__category {
    display: block;
    overflow: hidden;
    margin-top: 4rpx;
    color: var(--pm-color-text-muted);
    font-size: var(--pm-font-size-caption);
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}
</style>
