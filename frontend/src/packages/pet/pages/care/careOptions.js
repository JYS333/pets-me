export const CARE_TYPE_OPTIONS = Object.freeze([
  { label: '疫苗', value: 'vaccine' },
  { label: '驱虫', value: 'deworm' },
  { label: '绝育', value: 'neuter' },
  { label: '体检', value: 'checkup' },
  { label: '就诊', value: 'visit' },
  { label: '用药', value: 'medication' },
  { label: '其他治疗', value: 'other-treatment' },
])

export function getCareTypeOption(value) {
  return (
    CARE_TYPE_OPTIONS.find(item => item.value === value) ||
    CARE_TYPE_OPTIONS[CARE_TYPE_OPTIONS.length - 1]
  )
}

export function getCareTypeLabel(value) {
  return getCareTypeOption(value).label
}
