import { SUBSCRIPTION_TEMPLATES } from '@/config/subscriptions'

export async function requestSubscribe(templateKeys = []) {
  const templateIds = templateKeys
    .map(key => SUBSCRIPTION_TEMPLATES[key])
    .filter(Boolean)

  if (!templateIds.length) {
    return {
      accepted: [],
      rejected: [],
      unavailable: templateKeys,
    }
  }

  const result = await new Promise((resolve, reject) => {
    uni.requestSubscribeMessage({
      tmplIds: templateIds,
      success: resolve,
      fail: reject,
    })
  })

  const accepted = []
  const rejected = []

  templateIds.forEach(templateId => {
    if (result[templateId] === 'accept') accepted.push(templateId)
    if (result[templateId] === 'reject') rejected.push(templateId)
  })

  return {
    accepted,
    rejected,
    unavailable: [],
  }
}
