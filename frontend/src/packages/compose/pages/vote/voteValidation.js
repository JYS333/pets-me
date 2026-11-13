export function createDraftOption(index) {
  return {
    id: `option-draft-${index}`,
    text: '',
  }
}

export function validateVoteQuestion(question) {
  return question.trim() ? '' : '先写下想问大家的问题。'
}

export function validateVoteOption(option, options) {
  const value = option.text.trim()
  if (!value) return '填写这个选项。'

  const duplicateCount = options.filter(
    item => item.text.trim() === value,
  ).length
  return duplicateCount > 1 ? '选项不能重复。' : ''
}

export function validateVoteForm(question, options) {
  const questionError = validateVoteQuestion(question)
  const optionErrors = {}
  const normalizedOptions = options.map(option => option.text.trim())
  const seenOptions = new Set()

  options.forEach((option, index) => {
    const value = normalizedOptions[index]
    if (!value) {
      optionErrors[option.id] = '填写这个选项。'
      return
    }

    if (seenOptions.has(value)) {
      optionErrors[option.id] = '选项不能重复。'
    }
    seenOptions.add(value)
  })

  return {
    questionError,
    optionErrors,
    isValid:
      !questionError && Object.keys(optionErrors).length === 0,
  }
}
