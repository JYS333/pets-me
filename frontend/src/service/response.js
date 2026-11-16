import { RequestError } from '@/utils/request'

export function unwrapApiResponse(response) {
  if (
    !response ||
    typeof response !== 'object' ||
    typeof response.code !== 'number'
  ) {
    return response
  }

  if (response.code === 0) return response.data

  throw new RequestError(response.msg || '请求失败', {
    businessCode: response.code,
    response,
  })
}

export function unwrapCursorPage(response) {
  const data = unwrapApiResponse(response)
  return {
    list: data?.list || [],
    nextCursor: data?.nextCursor || '',
    hasMore: Boolean(data?.hasMore),
  }
}
