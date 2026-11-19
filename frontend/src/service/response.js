import { RequestError } from '@/utils/request'

const SUCCESS_API_CODES = new Set([0, 200, '0', '200', 'OK'])

export function unwrapApiResponse(response) {
  if (
    !response ||
    typeof response !== 'object' ||
    !Object.prototype.hasOwnProperty.call(response, 'code')
  ) {
    return response
  }

  if (SUCCESS_API_CODES.has(response.code)) return response.data

  throw new RequestError(response.message || response.msg || '请求失败', {
    businessCode: response.code,
    details: response.details,
    requestId: response.requestId,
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
