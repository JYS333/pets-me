import { computed, ref } from 'vue'
import { getImageInfo } from '@/utils/media'

/**
 * 统一动态详情图片数据、轮播序号和系统预览。
 */
export function usePostImageGallery(post) {
  const currentImageIndex = ref(0)
  const postImages = computed(() => {
    const gallery = Array.isArray(post.value?.images) ? post.value.images : []
    const normalizedGallery = gallery
      .map(normalizePostImage)
      .filter(image => image.url)

    if (normalizedGallery.length) return normalizedGallery
    return post.value?.coverUrl
      ? [{ url: post.value.coverUrl }]
      : []
  })

  function resetImageIndex() {
    currentImageIndex.value = 0
  }

  function handleImageChange(event) {
    currentImageIndex.value = Number(event.detail?.current) || 0
  }

  async function previewImage(index = currentImageIndex.value) {
    const sourceUrls = postImages.value.map(image => image.url)
    if (!sourceUrls.length) return

    const urls = await Promise.all(sourceUrls.map(resolvePreviewUrl))
    const current = urls[index] || urls[0]

    try {
      await new Promise((resolve, reject) => {
        uni.previewImage({
          current,
          urls,
          success: resolve,
          fail: reject,
        })
      })
    } catch {
      uni.$showToast('图片预览失败，请稍后重试')
    }
  }

  return {
    currentImageIndex,
    postImages,
    resetImageIndex,
    handleImageChange,
    previewImage,
  }
}

function normalizePostImage(image) {
  if (typeof image === 'string') return { url: image }
  return {
    url: image?.url || image?.tempFilePath || '',
    width: image?.width || 0,
    height: image?.height || 0,
  }
}

async function resolvePreviewUrl(url) {
  if (/^(https?:|wxfile:|file:)/.test(url)) return url

  try {
    const imageInfo = await getImageInfo(url)
    return imageInfo.path || url
  } catch {
    return url
  }
}
