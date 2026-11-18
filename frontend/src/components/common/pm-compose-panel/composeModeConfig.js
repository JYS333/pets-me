export const COMPOSE_MODE_OPTIONS = [
  { label: '发帖', value: 'post', icon: 'card-record', tone: 'primary' },
  {
    label: '发起投票',
    value: 'vote',
    icon: 'vote',
    tone: 'secondary',
  },
]

const COMPOSE_HEADINGS = {
  post: {
    eyebrow: 'CREATE SOMETHING',
    title: '记录，',
    accent: '这一刻。',
    tone: 'primary',
  },
  vote: {
    eyebrow: 'MAKE A CHOICE',
    title: '听听，',
    accent: '大家的选择。',
    tone: 'secondary',
  },
}

export function normalizeComposeMode(mode) {
  return mode === 'vote' ? 'vote' : 'post'
}

export function getComposeHeading(mode) {
  return COMPOSE_HEADINGS[normalizeComposeMode(mode)]
}
