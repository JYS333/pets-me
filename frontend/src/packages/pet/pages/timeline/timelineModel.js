import dayjs from 'dayjs'
import { formatDate } from '@/utils/format'
import {
  getCareTypeIcon,
  getCareTypeLabel,
  getCareTypeOption,
} from '../care/careOptions'

const CARE_SOURCE_META = Object.freeze({
  vaccine: {
    actionLabel: '去健康管理页管理',
  },
  deworm: {
    actionLabel: '去健康管理页管理',
  },
})

/**
 * 将时间线记录转换为本页编辑器使用的日期、时间和图片草稿。
 * @param {object|null} event 当前编辑记录，空值表示新增
 * @returns {object} 可编辑表单
 */
export function createTimelineForm(event = null) {
  const value = event?.occurredAt ? dayjs(event.occurredAt) : dayjs()
  const dateValue = value.isValid() ? value : dayjs()
  const content = [event?.title, event?.body]
    .map(item => String(item || '').trim())
    .filter(Boolean)
    .join('\n')

  return {
    id: event?.id || '',
    origin: event?.origin || 'manual',
    careType: event?.careType || '',
    sourceId: event?.sourceId || '',
    visibility: event?.visibility === 'public' ? 'public' : 'private',
    content,
    date: dateValue.format('YYYY-MM-DD'),
    time: dateValue.format('HH:mm'),
    // 编辑已有记录必须带上稳定 fileId（接口 photoFiles 与 photos 同序同数量），
    // 否则保存时照片会被当成「全删」
    photos: (event?.photos || []).map((url, index) => ({
      tempFilePath: url,
      remoteUrl: url,
      fileId: event?.photoFiles?.[index]?.fileId || '',
    })),
  }
}

/**
 * 合并输入的首行作为卡片标题，其余内容保留为正文。
 * @param {string} content 合并后的时间线文本
 * @returns {{ title: string, body: string }}
 */
export function splitTimelineContent(content) {
  const value = String(content || '').replace(/\r\n/g, '\n').trim()
  if (!value) return { title: '', body: '' }

  const [firstLine, ...remainingLines] = value.split('\n')
  let title = firstLine.trim()
  let bodyLines = remainingLines

  if (title.length > 40) {
    bodyLines = [title.slice(40), ...remainingLines]
    title = title.slice(0, 40)
  }

  return {
    title,
    body: bodyLines.join('\n').trim(),
  }
}

/**
 * 把本地日期和时间转换为带上海时区偏移的 ISO 时间。
 * @param {string} date `YYYY-MM-DD`
 * @param {string} time `HH:mm`
 * @returns {string} ISO 时间
 */
export function createOccurredAt(date, time) {
  return new Date(`${date}T${time}:00+08:00`).toISOString()
}

export function getTimelineSourceLabel(event) {
  if (event?.origin !== 'care') return '主人写下'
  return `${getCareTypeLabel(event?.careType)}记录`
}

export function getTimelineSourceIcon(event) {
  if (event?.origin !== 'care') return 'edit'
  return getCareTypeIcon(event?.careType)
}

export function getTimelineCareTypeClass(event) {
  if (event?.origin !== 'care') return ''
  return `timeline-entry--care-${getCareTypeOption(event?.careType).value}`
}

export function getCareManageLabel(event) {
  return (
    CARE_SOURCE_META[event?.careType]?.actionLabel ||
    '去照顾记录页管理'
  )
}

export function sortTimelineEvents(events) {
  return [...events].sort((left, right) => {
    const occurredDiff =
      new Date(right.occurredAt).getTime() -
      new Date(left.occurredAt).getTime()
    if (occurredDiff) return occurredDiff

    return String(right.id).localeCompare(String(left.id))
  })
}

export function hasTimelineSpacetime(event) {
  return Boolean(
    event?.spacetimeGroupId &&
      Number(event?.spacetimeVisibleCount) >= 2,
  )
}

export function timelineTitle(event) {
  return String(event?.title || '').trim() || '一张照片'
}

export function groupTimelineEvents(events) {
  const groups = new Map()
  events.forEach(event => {
    const key = formatDate(event.occurredAt, 'YYYY-MM')
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(event)
  })

  return [...groups.entries()].map(([key, items]) => ({
    key,
    label: formatDate(items[0].occurredAt, 'YYYY / MM月'),
    items,
  }))
}

export function timelineDateText(event) {
  return {
    date: formatDate(event?.occurredAt, 'MM.DD'),
    time: formatDate(event?.occurredAt, 'HH:mm'),
  }
}
