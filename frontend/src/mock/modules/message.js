import { throwIfMockError, waitForMock } from '../helpers.js'

const messages = [
  {
    id: 'message-1',
    type: 'interaction',
    title: '有人赞了你的动态',
    body: '豆包今天很乖，收获了一个新的赞。',
    createdAt: new Date(Date.now() - 12 * 60000).toISOString(),
    isRead: false,
    targetType: 'post',
    targetId: 'post-1',
  },
  {
    id: 'message-2',
    type: 'system',
    title: '内容未通过审核',
    body: '正文包含不适合公开展示的表达，请修改后重新提交。',
    createdAt: new Date(Date.now() - 30 * 60000).toISOString(),
    isRead: false,
    targetType: 'post_review',
    targetId: 'rejected-post-1',
  },
  {
    id: 'message-3',
    type: 'system',
    title: '欢迎来到 Pets Me',
    body: '记录宠物成长，也可以把日常分享给大家。',
    createdAt: new Date(Date.now() - 86400000).toISOString(),
    isRead: true,
    targetType: 'none',
    targetId: '',
  },
]

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

export async function mockFetchMessages() {
  await waitForMock()
  throwIfMockError('Mock 消息加载失败')
  return clone(messages)
}

export async function mockMarkMessagesRead(type = 'all') {
  await waitForMock()
  throwIfMockError('Mock 消息已读失败')

  messages.forEach(message => {
    if (type === 'all' || message.type === type) {
      message.isRead = true
    }
  })

  return { success: true }
}
