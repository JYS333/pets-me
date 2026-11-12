const MOCK_SCENARIO_KEY = 'pets-me:mock-scenario'

export const MOCK_SCENARIOS = Object.freeze({
  DEFAULT: 'default',
  EMPTY: 'empty',
  ERROR: 'error',
  SLOW: 'slow',
  UNAUTHORIZED: 'unauthorized',
})

export class MockError extends Error {
  constructor(message, details = {}) {
    super(message)
    this.name = 'MockError'
    Object.assign(this, details)
  }
}

export function getMockScenario() {
  return uni.getStorageSync(MOCK_SCENARIO_KEY) || MOCK_SCENARIOS.DEFAULT
}

export function setMockScenario(scenario) {
  if (scenario === MOCK_SCENARIOS.DEFAULT) {
    uni.removeStorageSync(MOCK_SCENARIO_KEY)
    return
  }

  uni.setStorageSync(MOCK_SCENARIO_KEY, scenario)
}

export function waitForMock() {
  const delay = getMockScenario() === MOCK_SCENARIOS.SLOW ? 1200 : 220
  return new Promise(resolve => setTimeout(resolve, delay))
}

export function throwIfMockError(message = 'Mock 接口模拟失败') {
  if (getMockScenario() === MOCK_SCENARIOS.ERROR) {
    throw new MockError(message, { code: 'MOCK_ERROR' })
  }
}
