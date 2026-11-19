export const CARE_TYPE_OPTIONS = Object.freeze([
  { label: '疫苗', value: 'vaccine' },
  { label: '驱虫', value: 'deworm' },
])

const CARE_TYPE_ICON_NAMES = Object.freeze({
  vaccine: 'vaccine',
  deworm: 'pill',
})

export function getCareTypeOption(value) {
  return (
    CARE_TYPE_OPTIONS.find(item => item.value === value) ||
    CARE_TYPE_OPTIONS[0]
  )
}

export function getCareTypeLabel(value) {
  return getCareTypeOption(value).label
}

export function getCareTypeIcon(value) {
  return CARE_TYPE_ICON_NAMES[value] || CARE_TYPE_ICON_NAMES['other-treatment']
}
