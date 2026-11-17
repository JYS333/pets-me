import {
  MBTI_DIMENSIONS,
  getMbtiResultType,
} from '../constants/mbti.js'

const QUESTIONS_PER_DIMENSION = 4

function shuffle(items, random) {
  const result = [...items]
  for (let index = result.length - 1; index > 0; index -= 1) {
    const target = Math.floor(random() * (index + 1))
    const current = result[index]
    result[index] = result[target]
    result[target] = current
  }
  return result
}

function createQuestionFromBank(item, random) {
  const options = item.options.map((option, index) => ({
    ...option,
    optionId:
      option.optionId ||
      `${item.id}:${option.key ?? option.id ?? index}`,
  }))

  return {
    ...item,
    options: shuffle(options, random),
  }
}

export function createMbtiTrial(questionBank, random = Math.random) {
  const dimensionQuestions = Object.fromEntries(
    MBTI_DIMENSIONS.map(dimension => [
      dimension.key,
      questionBank.filter(item => item.dimension === dimension.key),
    ]),
  )
  const baseQuestions = []
  const tieBreakers = {}

  MBTI_DIMENSIONS.forEach(dimension => {
    const questions = dimensionQuestions[dimension.key] || []
    const basePool = questions.filter(item => !item.isTiebreaker)
    const tieBreaker = questions.find(item => item.isTiebreaker)

    baseQuestions.push(
      ...shuffle(basePool, random)
        .slice(0, QUESTIONS_PER_DIMENSION)
        .map(item => createQuestionFromBank(item, random)),
    )
    if (tieBreaker) {
      tieBreakers[dimension.key] =
        createQuestionFromBank(tieBreaker, random)
    }
  })

  return {
    baseQuestions: shuffle(baseQuestions, random),
    tieBreakers,
  }
}

function getAnswerMap(answers) {
  return new Map(answers.map(answer => [answer.questionId, answer]))
}

function getBaseScores(baseQuestions, answerMap) {
  const scores = Object.fromEntries(
    MBTI_DIMENSIONS.map(dimension => [
      dimension.key,
      { high: 0, low: 0 },
    ]),
  )

  baseQuestions.forEach(question => {
    const answer = answerMap.get(question.id)
    if (answer) scores[question.dimension][answer.pole] += 1
  })
  return scores
}

export function getRequiredMbtiTieBreakers(trial, answers) {
  if (answers.length < trial.baseQuestions.length) return []
  const answerMap = getAnswerMap(answers)
  const scores = getBaseScores(trial.baseQuestions, answerMap)

  return MBTI_DIMENSIONS.flatMap(dimension => {
    const score = scores[dimension.key]
    if (score.high !== score.low) return []
    const tieBreaker = trial.tieBreakers[dimension.key]
    return tieBreaker ? [tieBreaker] : []
  })
}

export function getNextMbtiTieBreaker(trial, answers) {
  const answerMap = getAnswerMap(answers)
  return getRequiredMbtiTieBreakers(trial, answers)
    .find(tieBreaker => !answerMap.has(tieBreaker.id)) || null
}

export function calculateMbtiResult(trial, answers) {
  const answerMap = getAnswerMap(answers)
  const baseScores = getBaseScores(trial.baseQuestions, answerMap)
  const bitValues = []
  const scores = {}
  const percentages = {}
  const dimensionDetails = {}
  const tieBreaks = []

  for (const dimension of MBTI_DIMENSIONS) {
    const baseScore = { ...baseScores[dimension.key] }
    if (baseScore.high + baseScore.low !== QUESTIONS_PER_DIMENSION) {
      return null
    }

    let selectedPole = baseScore.high > baseScore.low ? 'high' : 'low'
    if (baseScore.high === baseScore.low) {
      const tieBreaker = trial.tieBreakers[dimension.key]
      const tieAnswer = tieBreaker ? answerMap.get(tieBreaker.id) : null
      if (!tieAnswer) return null
      selectedPole = tieAnswer.pole
      tieBreaks.push({
        dimension: dimension.key,
        questionId: tieBreaker.id,
        question: tieBreaker.question,
        selectedPole: tieAnswer.pole,
        selectedText: tieAnswer.text,
      })
    }

    bitValues.push(selectedPole === 'high' ? '1' : '0')
    scores[dimension.key] = baseScore
    percentages[dimension.key] = {
      high: baseScore.high * 25,
      low: baseScore.low * 25,
    }
    dimensionDetails[dimension.key] = {
      label: dimension.label,
      highLabel: dimension.highLabel,
      lowLabel: dimension.lowLabel,
      selectedPole,
      selectedLabel:
        selectedPole === 'high'
          ? dimension.highLabel
          : dimension.lowLabel,
    }
  }

  const bitKey = bitValues.join('')
  const type = getMbtiResultType(bitKey)
  if (!type) return null

  const questionSnapshot = [
    ...trial.baseQuestions,
    ...Object.values(trial.tieBreakers).filter(item =>
      answerMap.has(item.id),
    ),
  ]

  return {
    bitKey,
    typeCode: type.word,
    typeName: type.name,
    scores,
    percentages,
    dimensions: dimensionDetails,
    tieBreaks,
    questionSnapshot,
    answers: answers.map(answer => ({
      questionId: answer.questionId,
      optionId: answer.optionId,
      dimension: answer.dimension,
      question: answer.question,
      pole: answer.pole,
      selectedText: answer.text,
      isTiebreaker: answer.isTiebreaker,
    })),
  }
}
