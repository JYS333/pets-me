const POST_CONTENT_MAX_LENGTH = 1000

/**
 * 校验帖子正文，空字符串和全空格都视为未填写。
 * @param {string} content 帖子正文
 * @returns {string} 第一条正文错误，合法时返回空字符串
 */
export function getPostContentError(content) {
  const normalizedContent = String(content ?? '').trim()
  if (!normalizedContent) return '请填写帖子正文'
  if (normalizedContent.length > POST_CONTENT_MAX_LENGTH) {
    return '正文不能超过 1000 字'
  }
  return ''
}

/**
 * 按表单顺序返回第一条发帖校验错误。
 * @param {string} content 帖子正文
 * @param {Array<Object>} images 已选择的图片
 * @returns {string} 第一条校验错误，合法时返回空字符串
 */
export function getFirstPostValidationMessage(content, images = []) {
  return getPostContentError(content) ||
    (images.length ? '' : '请至少添加一张照片')
}
