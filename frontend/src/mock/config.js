/**
 * Mock 方法开关。
 * 真实接口完成后将对应方法改为 false，再补充真实请求实现。
 */
export const MOCK_METHODS = Object.freeze({
  'auth.login': true,
  'auth.verify': true,
  'auth.profile': true,
  'profile.public': true,
  'media.upload': true,
  'community.feed': true,
  'community.detail': true,
  'community.like': true,
  'community.dismiss-vote': true,
  'community.my-posts': true,
  'vote.detail': true,
  'vote.submit': true,
  'vote.reasons': true,
  'vote.my-votes': true,
  'community.create-post': true,
  'vote.create-vote': true,
  'pet.list': true,
  'pet.detail': true,
  'pet.save': true,
  'pet.popularity': true,
  'pet.like': true,
  'pet.ranking': true,
  'pet.care': true,
  'pet.care-save': true,
  'pet.timeline': true,
  'pet.milestones': true,
  'message.list': true,
  'message.read': true,
})

export function isMockEnabled(methodName) {
  return MOCK_METHODS[methodName] === true
}
