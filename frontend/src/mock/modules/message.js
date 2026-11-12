import { throwIfMockError, waitForMock } from '../helpers.js'

const messages = [
  {
    id: 'message-1',
    type: 'interaction',
    title: '有人赞了你的动态',
    body: '豆包今天很乖，收获了一个新的赞。',
    createdAt: new Date(Date.now() - 12 * 60000).toISOString(),
    isRead: false,
  },
  {
    id: 'message-2',
    type: 'service',
    title: '疫苗提醒',
    body: '豆包的狂犬疫苗将在 4 天后到期。',
    createdAt: new Date(Date.now() - 2 * 3600000).toISOString(),
    isRead: false,
  },
  {
    id: 'message-3',
    type: 'system',
    title: '欢迎来到 Pets Me',
    body: '记录宠物成长，也可以把日常分享给大家。',
    createdAt: new Date(Date.now() - 86400000).toISOString(),
    isRead: true,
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
