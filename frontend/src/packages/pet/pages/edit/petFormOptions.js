import { PET_SPECIES_OPTIONS } from '@/constants/pet'

export const speciesActions = PET_SPECIES_OPTIONS

export const genderActions = [
  { label: '男孩', value: 'male' },
  { label: '女孩', value: 'female' },
  { label: '未知', value: 'unknown' },
]

export const mbtiActions = [
  ...['INFP', 'ENFP', 'ISFP', 'ESFP', 'INTJ', 'ISTJ'].map(value => ({
    label: value,
    value,
  })),
  { label: '暂不设置', value: 'none' },
]

export const personalityOptions = [
  '亲人',
  '黏人',
  '活泼',
  '安静',
  '好奇',
  '独立',
  '慢热',
  '胆小',
]
