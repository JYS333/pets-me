import dayjs from 'dayjs'

export function formatDate(value, template = 'YYYY.MM.DD HH:mm') {
  return value ? dayjs(value).format(template) : ''
}

/**
 * 将大数字压缩为适合社区卡片展示的短格式。
 */
export function formatCompactNumber(value) {
  const number = Number(value)
  if (!Number.isFinite(number) || number <= 0) return '0'
  if (number < 1000) return String(Math.floor(number))
  if (number < 10000) return `${(number / 1000).toFixed(1).replace('.0', '')}k`
  if (number < 1000000) return `${(number / 10000).toFixed(1).replace('.0', '')}w`
  return '1m+'
}

export function isBlank(value) {
  if (value === null || value === undefined) return true
  if (typeof value === 'string') return value.trim() === ''
  if (Array.isArray(value)) return value.length === 0
  if (typeof value === 'object') return Object.keys(value).length === 0
  return false
}

export function calculateAgeText(birthday) {
  if (!birthday) return ''
  const birthDate = dayjs(birthday)
  if (!birthDate.isValid()) return ''

  const months = Math.max(0, dayjs().diff(birthDate, 'month'))
  if (months < 12) return `${months} 个月`

  const years = Math.floor(months / 12)
  const remainingMonths = months % 12
  return remainingMonths
    ? `${years} 岁 ${remainingMonths} 个月`
    : `${years} 岁`
}

/**
 * 陪伴天数从到家日开始计算，未填写到家日时不展示。
 */
export function calculateCompanionDays(homeDate) {
  if (!homeDate) return 0
  const startDate = dayjs(homeDate)
  if (!startDate.isValid()) return 0
  return Math.max(0, dayjs().startOf('day').diff(startDate.startOf('day'), 'day') + 1)
}
