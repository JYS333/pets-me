export const speciesActions = [
  { label: '猫猫', value: 'cat' },
  { label: '狗狗', value: 'dog' },
  { label: '兔兔', value: 'rabbit' },
  { label: '鸟类', value: 'bird' },
  { label: '其他', value: 'other' },
]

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
