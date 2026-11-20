import { fetchVoteReviewDetail } from '@/service/vote'

/**
 * 将审核详情中的服务端图片转为编辑器图片。
 * @param {Array<Object>} images 服务端图片
 * @returns {Array<Object>} 可直接预览并可原位重提的图片
 */
export function mapReviewImagesToEditorImages(images = []) {
  return images.map(image => ({
    fileId: image.fileId || '',
    url: image.url || '',
    tempFilePath: image.url || '',
    width: image.width || 0,
    height: image.height || 0,
    mime: image.mime || '',
    size: image.size || 0,
  }))
}

/**
 * 已有 fileId 的图片直接复用，只为新选择的本地图片执行上传。
 * @param {Array<Object>} images 编辑器图片
 * @param {(file: Object) => Promise<Object>} uploadImage 上传方法
 * @returns {Promise<Array<Object>>} 提交到业务接口的图片
 */
export async function uploadOrReuseImages(
  images,
  uploadImage,
  onProgress = () => {},
) {
  const uploadedImages = []
  for (const [index, image] of images.entries()) {
    onProgress(index + 1)
    if (image.fileId) {
      uploadedImages.push({
        fileId: image.fileId,
        url: image.url || image.tempFilePath || '',
        width: image.width || 0,
        height: image.height || 0,
      })
      continue
    }
    uploadedImages.push(await uploadImage(image))
  }
  return uploadedImages
}

/**
 * 构造帖子发布与重提共用的请求数据。
 * @param {Object} draft 编辑器草稿
 * @returns {Object} 帖子业务字段
 */
export function buildPostSubmissionPayload(draft) {
  const petIds = draft.selectedPets.map(pet => pet.id)
  const petCategoryL1Ids = [
    ...new Set(
      draft.selectedPets
        .map(pet => pet.category?.firstLevel?.id || '')
        .filter(Boolean),
    ),
  ]
  return {
    content: draft.content.trim(),
    images: draft.images,
    petIds,
    petCategoryL1Ids,
    // 兼容当前单宠字段，新接口以数组字段为准。
    petId: petIds[0] || '',
    petCategoryL1Id: petCategoryL1Ids[0] || '',
  }
}

/**
 * 构造投票发起与重提共用的请求数据。
 * @param {Object} draft 编辑器草稿
 * @returns {Object} 投票业务字段
 */
export function buildVoteSubmissionPayload(draft) {
  return {
    question: draft.question.trim(),
    options: draft.options.map(option => option.text.trim()),
    images: draft.images,
    durationHours: draft.durationHours,
    petId: draft.selectedPet?.id || '',
    petCategoryL1Id:
      draft.selectedPet?.category?.firstLevel?.id || '',
  }
}

export async function prepareVoteSubmission(draft, uploadImage, onProgress) {
  const uploadedImages = draft.images.length
    ? await uploadOrReuseImages(draft.images, uploadImage, onProgress)
    : []
  return buildVoteSubmissionPayload({
    ...draft,
    images: uploadedImages,
  })
}

export async function loadVoteReviewDraft(voteId) {
  const votePost = await fetchVoteReviewDetail(voteId)
  if (!canResubmitReview(votePost.reviewStatus)) {
    throw new Error('只有已驳回的投票可以重新提交')
  }
  return {
    question: votePost.vote?.question || '',
    options: (votePost.vote?.options || []).map(option => ({
      id: option.id,
      text: option.text || '',
    })),
    images: mapReviewImagesToEditorImages(votePost.vote?.images),
    durationHours: getVoteDurationHours(votePost),
    petId: votePost.vote?.petId || votePost.petId || '',
  }
}

/**
 * 仅允许驳回内容进入修改重提。
 * @param {string} reviewStatus 内容审核状态
 * @returns {boolean} 是否允许重提
 */
export function canResubmitReview(reviewStatus) {
  return reviewStatus === 'rejected'
}

/**
 * 从投票详情中恢复允许的开放时长。
 * @param {Object} votePost 投票内容
 * @returns {number} 24、48 或 72
 */
export function getVoteDurationHours(votePost) {
  const startedAt = new Date(votePost?.createdAt || '').getTime()
  const endsAt = new Date(votePost?.vote?.endsAt || '').getTime()
  if (!Number.isFinite(startedAt) || !Number.isFinite(endsAt)) return 24

  const hours = Math.round((endsAt - startedAt) / 3600000)
  return [24, 48, 72].includes(hours) ? hours : 24
}
