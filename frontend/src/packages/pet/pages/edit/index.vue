<template>
  <app-shell>
    <view class="pet-edit pm-page">
      <pm-navbar :title="isEdit ? '编辑档案' : '添加宠物'" />

      <scroll-view class="pet-edit__scroll" scroll-y :style="{ height: scrollHeight }">
        <view class="pet-edit__content pm-container">
          <pm-input
            v-model="form.name"
            label="名字"
            placeholder="宠物叫什么"
            :required="true"
            :maxlength="20"
          />

          <view class="pet-edit__field" @tap="isSpeciesVisible = true">
            <text class="pet-edit__label">物种</text>
            <text class="pet-edit__value">{{ speciesLabel }}</text>
          </view>

          <pm-input
            v-model="form.breed"
            label="品种"
            placeholder="例如柯基、中华田园猫"
            :required="true"
            :maxlength="30"
          />

          <view class="pet-edit__field" @tap="isGenderVisible = true">
            <text class="pet-edit__label">性别</text>
            <text class="pet-edit__value">{{ genderLabel }}</text>
          </view>

          <view class="pet-edit__dates">
            <picker mode="date" :value="form.birthday" @change="form.birthday = $event.detail.value">
              <view class="pet-edit__field">
                <text class="pet-edit__label">生日</text>
                <text class="pet-edit__value">{{ form.birthday || '请选择' }}</text>
              </view>
            </picker>
            <picker mode="date" :value="form.homeDate" @change="form.homeDate = $event.detail.value">
              <view class="pet-edit__field">
                <text class="pet-edit__label">到家日</text>
                <text class="pet-edit__value">{{ form.homeDate || '请选择' }}</text>
              </view>
            </picker>
          </view>

          <view class="pet-edit__field">
            <text class="pet-edit__label">绝育状态</text>
            <pm-switch v-model="form.neutered" />
          </view>

          <view class="pet-edit__personality">
            <text class="pet-edit__label">性格标签</text>
            <view class="pet-edit__tags">
              <view
                v-for="tag in personalityOptions"
                :key="tag"
                class="pet-edit__tag"
                :class="{ 'pet-edit__tag--active': form.personality.includes(tag) }"
                @tap="togglePersonality(tag)"
              >
                {{ tag }}
              </view>
            </view>
          </view>
        </view>
      </scroll-view>

      <view class="pet-edit__bottom pm-safe-bottom">
        <pm-button block :loading="isSaving" @click="save">
          保存档案
        </pm-button>
      </view>

      <pm-action-sheet
        v-model="isSpeciesVisible"
        title="选择物种"
        :actions="speciesActions"
        @select="selectSpecies"
      />
      <pm-action-sheet
        v-model="isGenderVisible"
        title="选择性别"
        :actions="genderActions"
        @select="selectGender"
      />
    </view>
  </app-shell>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '@/components/business/app-shell/index.vue'
import { requireAuthentication } from '@/composables/useAuthGuard'
import { useNavbar } from '@/composables/useNavbar'
import { fetchPetDetail, savePet } from '@/service/pet'

const { totalHeight } = useNavbar()
const petId = ref('')
const isLoading = ref(false)
const isSaving = ref(false)
const isSpeciesVisible = ref(false)
const isGenderVisible = ref(false)
const personalityOptions = ['粘人', '活泼', '安静', '爱散步', '爱晒太阳', '怕生']
const speciesActions = [
  { label: '猫猫', value: 'cat' },
  { label: '狗狗', value: 'dog' },
  { label: '其他', value: 'other' },
]
const genderActions = [
  { label: '男孩', value: 'male' },
  { label: '女孩', value: 'female' },
]
const form = reactive({
  name: '',
  species: 'dog',
  breed: '',
  gender: 'male',
  birthday: '',
  homeDate: '',
  neutered: false,
  personality: [],
})

const isEdit = computed(() => Boolean(petId.value))
const scrollHeight = computed(
  () =>
    `calc(100vh - ${totalHeight}px - 136rpx - env(safe-area-inset-bottom))`,
)
const speciesLabel = computed(
  () =>
    speciesActions.find(item => item.value === form.species)?.label ||
    '请选择',
)
const genderLabel = computed(
  () =>
    genderActions.find(item => item.value === form.gender)?.label ||
    '请选择',
)

function togglePersonality(tag) {
  const index = form.personality.indexOf(tag)
  if (index >= 0) {
    form.personality.splice(index, 1)
  } else {
    form.personality.push(tag)
  }
}

function selectSpecies(action) {
  form.species = action.value
}

function selectGender(action) {
  form.gender = action.value
}

async function loadPet() {
  if (!petId.value) return
  isLoading.value = true
  try {
    const pet = await fetchPetDetail(petId.value)
    Object.assign(form, {
      name: pet.name,
      species: pet.species,
      breed: pet.breed,
      gender: pet.gender,
      birthday: pet.birthday,
      homeDate: pet.homeDate,
      neutered: pet.neutered,
      personality: [...(pet.personality || [])],
    })
  } catch (error) {
    uni.$showToast(error?.message || '宠物资料加载失败')
  } finally {
    isLoading.value = false
  }
}

async function save() {
  if (isSaving.value) return
  if (!form.name.trim()) {
    uni.$showToast('请填写宠物名字')
    return
  }
  if (!form.breed.trim()) {
    uni.$showToast('请填写宠物品种')
    return
  }
  if (!(await requireAuthentication())) return

  isSaving.value = true
  try {
    await savePet({
      id: petId.value || undefined,
      ...form,
      name: form.name.trim(),
      breed: form.breed.trim(),
    })
    uni.$showToast(isEdit.value ? '档案已保存' : '宠物已添加')
    setTimeout(() => uni.$router.navigateBack(), 300)
  } catch (error) {
    uni.$showToast(error?.message || '保存失败')
  } finally {
    isSaving.value = false
  }
}

onLoad(options => {
  petId.value = options.petId || ''
  loadPet()
})
</script>

<style lang="scss" scoped>
@import './index.scss';
</style>
