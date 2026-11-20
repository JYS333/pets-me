import { APP_EVENTS } from '@/constants'

const PENDING_REVIEW_STATUS = 'pending_review'

function buildAuthor(author = {}) {
  return {
    id: author.id || '',
    nickname: author.nickname || '新用户',
    avatarUrl: author.avatarUrl || '',
  }
}

function buildImages(uploadedImages = [], localImages = []) {
  return uploadedImages.map((image, index) => ({
    url: image?.url || localImages[index]?.tempFilePath || '',
    width: image?.width || localImages[index]?.width || 0,
    height: image?.height || localImages[index]?.height || 0,
  }))
}

function emitPublishedFeedItem(contentType, item) {
  uni.$emit(APP_EVENTS.FEED_PUBLISHED, {
    contentType,
    item: {
      ...item,
      reviewStatus: PENDING_REVIEW_STATUS,
      isLocalPublished: true,
    },
  })
}

/**
 * 构造待审核帖子并通知社区流插入首位。
 * @param {Object} payload 已提交帖子的展示数据
 */
export function publishPendingPostFeedItem(payload) {
  const now = Date.now()
  const id = payload.id || `local-post-${now}`
  const images = buildImages(payload.uploadedImages, payload.localImages)
  const cover = images[0] || { url: '', width: 0, height: 0 }
  const petCategoryL1Ids = payload.petCategoryL1Ids || []

  emitPublishedFeedItem('post', {
    id,
    cardType: 'image',
    span: 1,
    content: payload.content || '分享了一张新的宠物照片',
    coverUrl: cover.url,
    imageWidth: cover.width || 900,
    imageHeight: cover.height || 1200,
    images,
    categoryL1Id: petCategoryL1Ids[0] || '',
    categoryL1Ids: petCategoryL1Ids,
    petIds: payload.selectedPets?.map(pet => pet.id) || [],
    author: buildAuthor(payload.author),
    likeCount: 0,
    isLiked: false,
    createdAt: new Date(now).toISOString(),
  })
}

/**
 * 构造待审核投票并通知社区流插入首位。
 * @param {Object} payload 已提交投票的展示数据
 */
export function publishPendingVoteFeedItem(payload) {
  const now = Date.now()
  const id = payload.id || `local-vote-${now}`
  const images = buildImages(payload.uploadedImages, payload.localImages)
  const options = (payload.options || []).map((text, index) => ({
    id: `option-${id}-${index + 1}`,
    text,
    voteCount: 0,
  }))

  emitPublishedFeedItem('vote', {
    id,
    cardType: 'vote',
    span: 2,
    categoryL1Id: payload.petCategoryL1Id || '',
    author: buildAuthor(payload.author),
    createdAt: new Date(now).toISOString(),
    vote: {
      id,
      question: payload.question || '',
      options,
      reasonCount: 0,
      images,
      hasVoted: false,
      selectedOptionId: '',
      totalVotes: 0,
      createdAt: new Date(now).toISOString(),
      endsAt: new Date(
        now + Number(payload.durationHours || 24) * 3600000,
      ).toISOString(),
    },
  })
}
