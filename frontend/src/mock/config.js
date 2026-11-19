/**
 * Mock 方法开关。
 * 真实接口完成后将对应方法改为 false，再补充真实请求实现。
 */
export const MOCK_METHODS = Object.freeze({
  'profile.public': false,
  'profile.search-users': false,
  'profile.update': false,
  'media.upload': false,
  'community.feed': false,
  'community.detail': false,
  'community.like': false,
  'community.delete-post': false,
  'community.dismiss-vote': false,
  'community.my-posts': false,
  'vote.detail': false,
  'vote.submit': false,
  'vote.reasons': false,
  'vote.my-votes': false,
  'vote.participated-votes': false,
  'community.create-post': false,
  'vote.create-vote': false,
  'vote.delete-vote': false,
  'pet.list': false,
  'pet.detail': false,
  'pet.save': false,
  'pet.delete': false,
  'pet.popularity': false,
  'pet.like': false,
  'pet.ranking': false,
  'pet.care': false,
  'pet.care-save': false,
  'pet.care-update': false,
  'pet.care-delete': false,
  'pet.timeline': false,
  'pet.timeline-save': false,
  'pet.timeline-update': false,
  'pet.timeline-delete': false,
  'pet.timeline-visibility': false,
  'pet.members': false,
  'pet.member-bind': false,
  'pet.member-remove': false,
  'pet.member-leave': false,
  'pet.categories': false,
  'pet.mbti-questions': false,
  'pet.mbti-result-save': false,
  'pet.mbti-results': false,
  'message.list': false,
  'message.read': false,
})

export function isMockEnabled(methodName) {
  return MOCK_METHODS[methodName] === true
}
