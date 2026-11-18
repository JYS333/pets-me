export const MBTI_DIMENSIONS = Object.freeze([
  {
    key: 'E',
    label: '精力',
    highLabel: '活跃',
    lowLabel: '安静',
    description: '日常活动与玩耍频率',
  },
  {
    key: 'A',
    label: '依恋',
    highLabel: '粘人',
    lowLabel: '独立',
    description: '对熟悉的人的亲密需求',
  },
  {
    key: 'B',
    label: '胆量',
    highLabel: '胆大',
    lowLabel: '胆小',
    description: '面对陌生事物和环境的反应',
  },
  {
    key: 'N',
    label: '情绪',
    highLabel: '敏感',
    lowLabel: '稳定',
    description: '面对应激事件与恢复速度',
  },
])

export const MBTI_RESULT_TYPES = Object.freeze({
  '1110': {
    word: 'GOGO',
    name: '永动小马达',
    portrait: '精力几乎用不完，喜欢参与家里的一切，对人和环境都充满好奇。情绪稳定，不容易被突发状况影响，是很好相处的陪伴型。',
    tags: ['运动健将', '社牛', '心态王者'],
    advice: '每天充分消耗精力，益智玩具防拆家',
  },
  '1111': {
    word: 'YOYO',
    name: '神经质',
    portrait: '精力旺盛，但情绪起伏大，兴奋和受惊都来得很快。生活越规律它越稳定，突然的声响和变化容易让它紧张。',
    tags: ['闪电侠', '敏感体质'],
    advice: '作息规律，避免突然惊吓',
  },
  '1100': {
    word: 'TAIL',
    name: '小尾巴',
    portrait: '对主人非常依赖，喜欢时刻跟随；但对陌生人很警惕，会先躲起来观察。它对熟悉的人毫无保留，对外人保持距离。',
    tags: ['跟脚', '亲熟人社恐'],
    advice: '陌生人来访给它留退路，别强迫营业',
  },
  '1101': {
    word: 'DRAMA',
    name: '戏精本精',
    portrait: '粘人、好动，对环境变化敏感，容易一惊一乍。固定的作息和安静的环境能明显降低它的紧张感。',
    tags: ['戏精', '粘人精'],
    advice: '环境稳定，多安抚少吓唬',
  },
  '1010': {
    word: 'DORA',
    name: '探险家',
    portrait: '独立、大胆、情绪稳定，喜欢探索自己的领地，对主人没有很强的依赖。它能照顾好自己，也很好带出门。',
    tags: ['独立', '领导范'],
    advice: '给足探索空间，外出牵好绳',
  },
  '1011': {
    word: 'NINJA',
    name: '神出鬼没',
    portrait: '独立行动，胆大但警觉性很高，对家里的任何变化都会第一时间察觉。它不主动惹麻烦，但会自行"检查"新东西。',
    tags: ['忍者', '独行侠'],
    advice: '贵重物品收好，精力要消耗',
  },
  '1000': {
    word: 'DJ',
    name: '自嗨',
    portrait: '精力旺盛且独立，自己就能玩得很投入，对陪伴的需求不高。它享受自己的世界，偶尔也需要你主动加入。',
    tags: ['独立游戏宅', '气氛组'],
    advice: '主动陪玩，它也需要互动',
  },
  '1001': {
    word: 'AFK',
    name: '非诚勿扰',
    portrait: '独立且敏感，人多或嘈杂时倾向回避，容易受惊。比起适应社交，一个安静的角落对它更重要。',
    tags: ['隐形猫', '玻璃心'],
    advice: '减少应激源，躲藏处必备',
  },
  '0110': {
    word: 'ANGEL',
    name: '人间小天使',
    portrait: '情绪稳定、亲人、适应力强，几乎不用主人操心。它和大多数环境、大多数人都能友好相处。',
    tags: ['天使', '梦中情猫'],
    advice: '保持现状，好好珍惜',
  },
  '0111': {
    word: 'EMO',
    name: '粘人小作精',
    portrait: '非常粘人，但情绪敏感，对主人的语气和态度反应明显。安抚有效，呵斥有害，它的情绪来得快去得也快。',
    tags: ['妈宝', '高需求'],
    advice: '温柔以待，避免呵斥',
  },
  '0100': {
    word: 'USB',
    name: 'only you',
    portrait: '对主人高度依恋，只亲近熟悉的人，对陌生人一律保持距离。它不需要社交训练，你就是它全部的安全感来源。',
    tags: ['专属抱枕', '窝里亲'],
    advice: '外出没自信别硬来',
  },
  '0101': {
    word: 'SNAIL',
    name: '移动城堡',
    portrait: '粘人、恋家，对环境变化敏感，外出容易紧张。熟悉的环境是它安全感的全部来源。',
    tags: ['恋家', '高需求'],
    advice: '减少外出，家里布置安全感角落',
  },
  '0010': {
    word: 'KING',
    name: '陛下',
    portrait: '独立、稳重、胆大，有自己的节奏，不依赖主人。它允许你进入它的领地，但相处规则由它定。',
    tags: ['高冷', '审视'],
    advice: '尊重边界，它自有节奏',
  },
  '0011': {
    word: 'HULK',
    name: '绿巨人',
    portrait: '独立胆大，但情绪敏感、自尊心强，被冒犯时会直接表达不满。它吃软不吃硬，强行的互动只会适得其反。',
    tags: ['暴躁', '敏感'],
    advice: '别硬碰硬，顺着毛捋',
  },
  '0000': {
    word: 'TREE',
    name: '树',
    portrait: '安静、稳定、独立，活动量很低，大部分时间都在休息。它对自己的生活状态很满意，不需要太多干预。',
    tags: ['佛系', '岁月静好'],
    advice: '保持现状，它很满意',
  },
  '0001': {
    word: 'SLEEP',
    name: '睡不醒',
    portrait: '大部分时间在睡觉，睡得浅且容易焦虑，轻微动静就会惊醒。安静稳定的睡眠环境是它最重要的需求。',
    tags: ['睡神', '玻璃心'],
    advice: '睡眠勿扰，焦虑时安静陪伴',
  },
})

export function getMbtiResultType(bitKey) {
  return MBTI_RESULT_TYPES[bitKey] || null
}
