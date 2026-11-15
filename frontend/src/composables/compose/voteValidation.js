// 社区创作层与独立投票页共用字段校验规则。
export function createDraftOption(index) {
  return {
    id: `option-draft-${index}`,
    text: '',
  }
}

export function getFirstVoteValidationMessage(question, options) {
  if (!question.trim()) return '请填写投票问题'

  const normalizedOptions = options.map(option => option.text.trim())
  const seenOptions = new Set()

  for (let index = 0; index < normalizedOptions.length; index += 1) {
    const value = normalizedOptions[index]
    if (!value) return `请填写选项 ${index + 1}`
    if (seenOptions.has(value)) {
      return `选项 ${index + 1} 不能与前面的选项重复`
    }
    seenOptions.add(value)
  }

  return ''
}
