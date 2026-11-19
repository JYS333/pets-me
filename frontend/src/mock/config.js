/**
 * Mock 方法开关。
 * 真实接口完成后将对应方法改为 false，再补充真实请求实现。
 */
export const MOCK_METHODS = Object.freeze({
  'profile.public': true,
  'profile.search-users': true,
  'profile.update': true,
  'media.upload': true,
  'community.feed': true,
  'community.detail': true,
  'community.like': true,
  'community.delete-post': true,
  'community.dismiss-vote': true,
  'community.my-posts': true,
  'vote.detail': true,
  'vote.submit': true,
  'vote.reasons': true,
  'vote.my-votes': true,
  'vote.participated-votes': true,
  'community.create-post': true,
  'vote.create-vote': true,
  'vote.delete-vote': true,
  'pet.list': true,
  'pet.detail': true,
  'pet.save': true,
  'pet.delete': true,
  'pet.popularity': true,
  'pet.like': true,
  'pet.ranking': true,
  'pet.care': true,
  'pet.care-save': true,
  'pet.care-update': true,
  'pet.care-delete': true,
  'pet.timeline': true,
  'pet.timeline-save': true,
  'pet.timeline-update': true,
  'pet.timeline-delete': true,
  'pet.timeline-visibility': true,
  'pet.members': true,
  'pet.member-bind': true,
  'pet.member-remove': true,
  'pet.member-leave': true,
  'pet.categories': true,
  'pet.mbti-questions': true,
  'pet.mbti-result-save': true,
  'pet.mbti-results': true,
  'message.list': true,
  'message.read': true,
})

export function isMockEnabled(methodName) {
  return MOCK_METHODS[methodName] === true
}
