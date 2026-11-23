import request from '@/utils/request'

// 通用资源式数据接口（/pet-admin/{resource}）
export function listResource(resource, query) {
  return request({ url: `/pet-admin/${resource}/list`, method: 'get', params: query })
}

export function getResource(resource, id) {
  return request({ url: `/pet-admin/${resource}/${id}`, method: 'get' })
}

export function addResource(resource, data) {
  return request({ url: `/pet-admin/${resource}`, method: 'post', data })
}

export function updateResource(resource, data) {
  return request({ url: `/pet-admin/${resource}`, method: 'put', data })
}

export function delResource(resource, ids) {
  return request({ url: `/pet-admin/${resource}/${ids}`, method: 'delete' })
}

// 内容审核
export function reviewAudit(auditId, data) {
  return request({ url: `/pet-admin/moderation/audits/${auditId}/review`, method: 'post', data })
}

export function takeDownPost(postId, data) {
  return request({ url: `/pet-admin/moderation/posts/${postId}/take-down`, method: 'post', data })
}

export function handleReport(reportId, data) {
  return request({ url: `/pet-admin/moderation/reports/${reportId}/handle`, method: 'post', data })
}

// 任务与榜单
export function settleRanking(period) {
  return request({
    url: '/pet-admin/moderation/tasks/settle-ranking',
    method: 'post',
    params: { period }
  })
}

export function closeVotes() {
  return request({ url: '/pet-admin/moderation/tasks/close-votes', method: 'post' })
}

export function careReminders() {
  return request({ url: '/pet-admin/moderation/tasks/care-reminders', method: 'post' })
}

export function mediaCleanup() {
  return request({ url: '/pet-admin/moderation/tasks/media-cleanup', method: 'post' })
}

// 白名单手机号（小程序手工认证号码维护）
export function listPhoneWhitelist(query) {
  return request({ url: '/pet-admin/phone-whitelist/list', method: 'get', params: query })
}

export function addPhoneWhitelist(data) {
  return request({ url: '/pet-admin/phone-whitelist', method: 'post', data })
}

export function updatePhoneWhitelist(data) {
  return request({ url: '/pet-admin/phone-whitelist', method: 'put', data })
}

export function delPhoneWhitelist(id) {
  return request({ url: `/pet-admin/phone-whitelist/${id}`, method: 'delete' })
}

// 固定页面分享配置
export function listShareConfigs(query) {
  return request({ url: '/pet-admin/share-configs/list', method: 'get', params: query })
}

export function addShareConfig(data) {
  return request({ url: '/pet-admin/share-configs', method: 'post', data })
}

export function updateShareConfig(data) {
  return request({ url: `/pet-admin/share-configs/${data.id}`, method: 'put', data })
}

export function delShareConfig(id) {
  return request({ url: `/pet-admin/share-configs/${id}`, method: 'delete' })
}

// 内容查看（聚合：图片/作者/关联宠物/投票选项）
export function listContentPosts(query) {
  return request({ url: '/pet-admin/content/posts', method: 'get', params: query })
}

export function getContentPost(postId) {
  return request({ url: `/pet-admin/content/posts/${postId}`, method: 'get' })
}

export function delContentPost(postId) {
  return request({ url: `/pet-admin/content/posts/${postId}`, method: 'delete' })
}

export function listContentPets(query) {
  return request({ url: '/pet-admin/content/pets', method: 'get', params: query })
}

export function getContentPet(petId) {
  return request({ url: `/pet-admin/content/pets/${petId}`, method: 'get' })
}

export function listContentMedia(query) {
  return request({ url: '/pet-admin/content/media', method: 'get', params: query })
}

// 省市区行政区划维护（小程序选择器与 IP 归属地）
export function listRegions(query) {
  return request({ url: '/pet-admin/region/list', method: 'get', params: query })
}

export function getRegion(id) {
  return request({ url: `/pet-admin/region/${id}`, method: 'get' })
}

export function addRegion(data) {
  return request({ url: '/pet-admin/region', method: 'post', data })
}

export function updateRegion(data) {
  return request({ url: '/pet-admin/region', method: 'put', data })
}

export function delRegion(id) {
  return request({ url: `/pet-admin/region/${id}`, method: 'delete' })
}

// 小程序用户管理
export function listRegisteredUsers(query) {
  return request({ url: '/pet-admin/users/list', method: 'get', params: query })
}

export function getRegisteredUser(userId) {
  return request({ url: `/pet-admin/users/${userId}`, method: 'get' })
}

export function updateRegisteredUserStatus(userId, data) {
  return request({ url: `/pet-admin/users/${userId}/status`, method: 'post', data })
}

export function listRegisteredUserStatusLogs(userId, query) {
  return request({ url: `/pet-admin/users/${userId}/status-logs`, method: 'get', params: query })
}

export function listRegisteredUserContent(userId, query) {
  return request({ url: `/pet-admin/users/${userId}/content`, method: 'get', params: query })
}

// 站内信（消息）管理
export function listMessages(query) {
  return request({ url: '/pet-admin/messages/list', method: 'get', params: query })
}

export function getMessageStats(query) {
  return request({ url: '/pet-admin/messages/stats', method: 'get', params: query })
}

export function sendMessage(data) {
  return request({ url: '/pet-admin/messages/send', method: 'post', data })
}

// 页面图片配置（分享图、Banner 等按 key 取图）
export function listPageAssets(query) {
  return request({ url: '/pet-admin/page-assets/list', method: 'get', params: query })
}

export function listPageAssetKeys() {
  return request({ url: '/pet-admin/page-assets/keys', method: 'get' })
}

export function getPageAsset(id) {
  return request({ url: `/pet-admin/page-assets/${id}`, method: 'get' })
}

export function addPageAsset(data) {
  return request({ url: '/pet-admin/page-assets', method: 'post', data })
}

export function updatePageAsset(data) {
  return request({ url: '/pet-admin/page-assets', method: 'put', data })
}

export function delPageAsset(ids) {
  return request({ url: `/pet-admin/page-assets/${ids}`, method: 'delete' })
}

// 上传页面图片：返回 fileId/url/width/height，供新建配置引用
export function uploadPageAssetImage(file) {
  const data = new FormData()
  data.append('file', file)
  return request({
    url: '/pet-admin/page-assets/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data', repeatSubmit: false },
    timeout: 60000,
    data
  })
}
