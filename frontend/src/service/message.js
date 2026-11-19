import { isMockEnabled } from '@/mock/config'
import {
  mockFetchMessages,
  mockMarkMessagesRead,
} from '@/mock/modules/message'
import request from '@/utils/request'
import { unwrapApiResponse } from './response'

export function fetchMessages() {
  if (isMockEnabled('message.list')) return mockFetchMessages()
  return request({ url: '/messages', method: 'GET' })
    .then(unwrapApiResponse)
}

export function markMessagesRead(type = 'all') {
  if (isMockEnabled('message.read')) return mockMarkMessagesRead(type)
  return request({
    url: '/messages/read',
    method: 'POST',
    data: { type },
  }).then(unwrapApiResponse)
}
