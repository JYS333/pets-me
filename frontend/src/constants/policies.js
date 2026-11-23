export const POLICY_TYPES = Object.freeze({
  PRIVACY: 'privacy',
  COMMUNITY_GUIDELINES: 'community-guidelines',
  DISCLAIMER: 'disclaimer',
})

export const POLICY_PAGE_PATH = '/packages/profile/pages/policy/index'

function createPolicyPlaceholder(title) {
  return [
    `<p>这里是《${title}》的正文占位内容。</p>`,
    '<p>当前展示为占位文本，正式内容将在后续替换。</p>',
  ].join('')
}

function createPolicyDocument(document) {
  return Object.freeze({
    ...document,
    keywords: Object.freeze(document.keywords),
    content: createPolicyPlaceholder(document.title),
  })
}

export const POLICY_DOCUMENTS = Object.freeze([
  createPolicyDocument({
    type: POLICY_TYPES.PRIVACY,
    title: 'PetsMe用户隐私协议',
    keywords: [
      'privacy',
      'user-privacy',
      '用户隐私协议',
      'petsme用户隐私协议',
      '隐私协议',
      '隐私政策',
    ],
  }),
  createPolicyDocument({
    type: POLICY_TYPES.COMMUNITY_GUIDELINES,
    title: '社区内容规范',
    keywords: [
      'community',
      'community-guidelines',
      '社区内容规范',
      '社区规范',
      '内容规范',
    ],
  }),
  createPolicyDocument({
    type: POLICY_TYPES.DISCLAIMER,
    title: '免责声明',
    keywords: ['disclaimer', '免责声明'],
  }),
])

function normalizePolicyKeyword(keyword) {
  const rawKeyword = String(keyword || '').trim()
  if (!rawKeyword) return ''

  let decodedKeyword = rawKeyword
  try {
    decodedKeyword = decodeURIComponent(rawKeyword)
  } catch {
    // Keep the original value when the caller passes a malformed encoded keyword.
  }

  return decodedKeyword
    .toLocaleLowerCase()
    .replace(/[《》\s]/g, '')
}

export function findPolicyByKeyword(keyword) {
  const normalizedKeyword = normalizePolicyKeyword(keyword)
  if (!normalizedKeyword) return POLICY_DOCUMENTS[0]

  return POLICY_DOCUMENTS.find(policyDocument => {
    const searchableValues = [
      policyDocument.type,
      policyDocument.title,
      ...policyDocument.keywords,
    ].map(normalizePolicyKeyword)

    return searchableValues.some(value => {
      if (value === normalizedKeyword) return true

      return (
        (normalizedKeyword.length >= 2 && value.includes(normalizedKeyword))
        || (value.length >= 2 && normalizedKeyword.includes(value))
      )
    })
  }) || null
}

export function createPolicyUrl(keyword = POLICY_TYPES.PRIVACY) {
  return `${POLICY_PAGE_PATH}?keyword=${encodeURIComponent(keyword)}`
}
