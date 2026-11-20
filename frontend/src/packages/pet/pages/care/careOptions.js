export const CARE_TYPE_OPTIONS = Object.freeze([
  { label: '疫苗', value: 'vaccine' },
  { label: '驱虫', value: 'deworm' },
  { label: '绝育', value: 'neuter' },
  { label: '体检', value: 'checkup' },
  { label: '就诊', value: 'visit' },
  { label: '洗护', value: 'grooming' },
  { label: '用药', value: 'medication' },
  { label: '其他治疗', value: 'other-treatment' },
])

const CARE_TYPE_ICON_NAMES = Object.freeze({
  vaccine: 'vaccine',
  deworm: 'pill',
  neuter: 'sterilization',
  checkup: 'temperature',
  visit: 'diagnosis',
  grooming: 'wash',
  medication: 'pill',
  'other-treatment': 'medical-case',
})

export function getCareTypeOption(value) {
  return (
    CARE_TYPE_OPTIONS.find(item => item.value === value) ||
    CARE_TYPE_OPTIONS[CARE_TYPE_OPTIONS.length - 1]
  )
}

export function getCareTypeLabel(value) {
  return getCareTypeOption(value).label
}

export function getCareTypeIcon(value) {
  return CARE_TYPE_ICON_NAMES[value] || CARE_TYPE_ICON_NAMES['other-treatment']
}
