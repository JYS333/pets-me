import {
  throwIfMockError,
  waitForMock,
} from '../helpers.js'
import { mockUpdatePetAvatar } from './pet.js'

const manifest = {
  version: 'mock-1',
  bases: [
    {
      id: 'dog-corgi',
      name: '柯基',
      species: 'dog',
      previewUrl: '/static/images/mock-corgi.png',
      imageUrl: '/static/images/mock-corgi.png',
    },
    {
      id: 'cat-tabby',
      name: '狸花猫',
      species: 'cat',
      previewUrl: '/static/images/mock-cat-window.png',
      imageUrl: '/static/images/mock-cat-window.png',
    },
    {
      id: 'cat-white',
      name: '白猫',
      species: 'cat',
      previewUrl: '/static/images/mock-cat-plant.png',
      imageUrl: '/static/images/mock-cat-plant.png',
    },
  ],
  coatColors: [
    { id: 'honey', name: '蜂蜜色', value: '#E8A25A' },
    { id: 'cream', name: '奶油色', value: '#F2E3D0' },
    { id: 'charcoal', name: '炭灰色', value: '#6B625D' },
    { id: 'sage', name: '鼠尾草', value: '#8EA38C' },
  ],
  patterns: [
    { id: 'none', name: '纯色' },
    { id: 'mask', name: '面罩纹' },
    { id: 'stripe', name: '虎斑纹' },
    { id: 'socks', name: '白袜' },
  ],
  eyeColors: [
    { id: 'green', name: '绿色', value: '#5B8C5A' },
    { id: 'amber', name: '琥珀', value: '#C9873D' },
    { id: 'blue', name: '蓝色', value: '#6C91B3' },
  ],
  pawColors: [
    { id: 'pink', name: '粉色', value: '#EAB8B2' },
    { id: 'cream', name: '奶油', value: '#F2E3D0' },
    { id: 'brown', name: '棕色', value: '#A2755A' },
  ],
  tails: [
    { id: 'short', name: '短尾', species: 'dog', breedId: 'dog-corgi' },
    { id: 'long', name: '长尾', species: 'dog', breedId: 'dog-corgi' },
  ],
}

export async function mockFetchEditorManifest() {
  await waitForMock()
  throwIfMockError('Mock 形象资产加载失败')
  return JSON.parse(JSON.stringify(manifest))
}

export async function mockSaveAvatarConfig(petId, config) {
  await waitForMock()
  throwIfMockError('Mock 形象保存失败')
  const base = manifest.bases.find(item => item.id === config.baseId)
  const imageUrl = base?.imageUrl || '/static/images/default-avatar.png'
  mockUpdatePetAvatar(petId, imageUrl)

  return {
    staticImageUrl: imageUrl,
    frameUrls: [],
    config: JSON.parse(JSON.stringify(config)),
  }
}
