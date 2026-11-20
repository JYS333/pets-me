import { DEFAULT_HOME_PAGE } from './index'

export const DEFAULT_SHARE_TITLE = 'Pets Me｜记录每一份陪伴。'
export const DEFAULT_SHARE_IMAGE_URL = '/static/images/share-default.jpg'

export const SHARE_CONFIG_KEYS = Object.freeze({
  COMMUNITY_HOME: 'community_home',
  MINE_HOME: 'mine_home',
})

export const COMMUNITY_HOME_SHARE_DEFAULT = Object.freeze({
  title: 'Pets Me｜小生活，大陪伴。',
  imageUrl: DEFAULT_SHARE_IMAGE_URL,
  link: DEFAULT_HOME_PAGE,
})

export const MINE_HOME_SHARE_DEFAULT = Object.freeze({
  title: 'Pets Me｜记录你和宠物的小世界。',
  imageUrl: DEFAULT_SHARE_IMAGE_URL,
  link: '/pages/mine/index',
})
