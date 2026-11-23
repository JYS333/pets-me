import { formatCompactNumber } from './format'

const PROFILE_STAT_DEFINITIONS = Object.freeze([
  {
    label: '发布内容',
    read: stats =>
      (Number(stats.postCount) || 0)
      + (Number(stats.createdVoteCount) || 0),
  },
  {
    label: '累计获赞',
    read: stats => stats.likeCount,
  },
  {
    label: '获得喜爱',
    read: stats => stats.petLikeCount,
  },
  {
    label: '我的粉丝',
    read: stats => stats.followerCount,
  },
])

/**
 * 统一“我的”页与公开主页的用户统计口径。
 */
export function buildProfileStats(stats = {}) {
  const source = stats || {}
  return PROFILE_STAT_DEFINITIONS.map(item => ({
    label: item.label,
    value: formatCompactNumber(item.read(source)),
  }))
}

export function buildEmptyProfileStats() {
  return PROFILE_STAT_DEFINITIONS.map(item => ({
    label: item.label,
    value: '—',
  }))
}
