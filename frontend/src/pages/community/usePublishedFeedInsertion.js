import {
  nextTick,
  onBeforeUnmount,
  onMounted,
} from 'vue'
import { APP_EVENTS } from '@/constants'

/**
 * 将发布成功的待审核内容插入对应社区流首位。
 * 本地项只保留到下一次接口刷新或重新加载。
 */
export function usePublishedFeedInsertion({
  postStream,
  voteStream,
  activeContentType,
  loadStream,
  getViewport,
}) {
  async function handlePublishedFeedItem({ contentType, item } = {}) {
    if (!item?.id || !['post', 'vote'].includes(contentType)) return

    const stream = contentType === 'vote' ? voteStream : postStream
    if (!stream.hasLoaded) {
      await loadStream(contentType, { reset: true })
    }

    stream.items = [
      item,
      ...stream.items.filter(existingItem => existingItem.id !== item.id),
    ]
    stream.hasLoaded = true
    stream.initialError = ''
    stream.loadMoreError = ''
    stream.isInitialLoading = false

    if (activeContentType.value !== contentType) return
    stream.scrollTop = 0
    await nextTick()
    getViewport(contentType)?.scrollToTop?.()
  }

  onMounted(() => {
    uni.$on(APP_EVENTS.FEED_PUBLISHED, handlePublishedFeedItem)
  })

  onBeforeUnmount(() => {
    uni.$off(APP_EVENTS.FEED_PUBLISHED, handlePublishedFeedItem)
  })

  return {
    handlePublishedFeedItem,
  }
}
