import { reactive } from 'vue'
import { fetchFeed } from '@/service/community'

export const COMMUNITY_PAGE_SIZE = 10

export function createCommunityStream(contentType) {
  return reactive({
    contentType,
    items: [],
    category: 'all',
    sort: 'recommended',
    currentPage: 1,
    hasMore: true,
    isInitialLoading: contentType === 'post',
    isRefreshing: false,
    isLoadingMore: false,
    initialError: '',
    loadMoreError: '',
    hasLoaded: false,
    scrollTop: 0,
    requestSequence: 0,
  })
}

export function getCommunityStreamStatus(stream) {
  if (stream.isLoadingMore) return 'loading'
  if (stream.loadMoreError) return 'error'
  if (!stream.hasMore) return 'no-more'
  return 'idle'
}

export async function loadCommunityStream(stream, { reset = false } = {}) {
  if (!reset && (stream.isLoadingMore || !stream.hasMore)) return

  const sequence = ++stream.requestSequence
  if (reset) {
    stream.currentPage = 1
    stream.hasMore = true
    stream.initialError = ''
    stream.loadMoreError = ''
    if (!stream.isRefreshing) stream.isInitialLoading = true
  } else {
    stream.isLoadingMore = true
    stream.loadMoreError = ''
  }

  try {
    const result = await fetchFeed({
      contentType: stream.contentType,
      page: stream.currentPage,
      pageSize: COMMUNITY_PAGE_SIZE,
      category: stream.category,
      sort: stream.sort,
    })
    if (sequence !== stream.requestSequence) return

    stream.items = reset
      ? result.list
      : [...stream.items, ...result.list]
    stream.hasMore = result.hasMore
    stream.currentPage += 1
    stream.hasLoaded = true
  } catch (error) {
    const message = error?.message || '请稍后重试'
    if (reset) stream.initialError = message
    else stream.loadMoreError = message
  } finally {
    if (sequence === stream.requestSequence) {
      stream.isInitialLoading = false
      stream.isLoadingMore = false
    }
  }
}
