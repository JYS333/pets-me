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
    portrait: '精力爆棚还粘人胆大，完美陪伴型',
    tags: ['运动健将', '社牛', '心态王者'],
    advice: '每天充分消耗精力，益智玩具防拆家',
  },
  '1111': {
    word: 'YOYO',
    name: '溜溜球型',
    portrait: '疯起来一阵风，但玻璃心说炸就炸',
    tags: ['闪电侠', '敏感体质'],
    advice: '作息规律，避免突然惊吓',
  },
  '1100': {
    word: 'TAIL',
    name: '人形尾巴型',
    portrait: '你是它的人形挂件位，对外秒怂的窝里横',
    tags: ['跟脚', '亲熟人社恐'],
    advice: '陌生人来访给它留退路，别强迫营业',
  },
  '1101': {
    word: 'DRAMA',
    name: '一惊一乍戏精',
    portrait: '粘人好动又胆小敏感，每天都在演一出大戏',
    tags: ['戏精', '粘人精'],
    advice: '环境稳定，多安抚少吓唬',
  },
  '1010': {
    word: 'DORA',
    name: '探险家型',
    portrait: '独立胆大又稳，自己巡自己的逻',
    tags: ['独立', '领导范'],
    advice: '给足探索空间，外出牵好绳',
  },
  '1011': {
    word: 'NINJA',
    name: '神出鬼没型',
    portrait: '独来独往、胆大、永远紧绷一根神经，偷感拉满',
    tags: ['忍者', '独行侠'],
    advice: '贵重物品收好，精力要消耗',
  },
  '1000': {
    word: 'DJ',
    name: '自嗨打碟型',
    portrait: '精力全花在客厅自己跟自己嗨',
    tags: ['独立游戏宅', '气氛组'],
    advice: '主动陪玩，它也需要互动',
  },
  '1001': {
    word: 'AFK',
    name: '人已离线型',
    portrait: '人一多就离开键盘，风吹草动就弹飞',
    tags: ['隐形猫', '玻璃心'],
    advice: '减少应激源，躲藏处必备',
  },
  '0110': {
    word: 'ANGEL',
    name: '人间小天使',
    portrait: '淡定粘人胆大，完美伴侣',
    tags: ['天使', '梦中情猫'],
    advice: '没啥建议，好好珍惜',
  },
  '0111': {
    word: 'EMO',
    name: '嘤嘤怪型',
    portrait: '粘人但秒 emo，什么都得顺着毛哄',
    tags: ['妈宝', '高需求'],
    advice: '温柔以待，避免呵斥，情绪来得快去得快',
  },
  '0100': {
    word: 'USB',
    name: '只认你型',
    portrait: '只插你这一个接口，别人一律无法识别',
    tags: ['专属抱枕', '窝里亲'],
    advice: '它是你的专属抱枕，外出没自信别硬来',
  },
  '0101': {
    word: 'SNAIL',
    name: '移动的家型',
    portrait: '粘人又极度恋家敏感，出门即地狱',
    tags: ['恋家', '高需求'],
    advice: '减少外出，家里布置安全感角落',
  },
  '0010': {
    word: 'KING',
    name: '陛下型',
    portrait: '独立胆大且稳，居高临下审视你和这个家',
    tags: ['高冷', '审视'],
    advice: '尊重边界，它自有节奏',
  },
  '0011': {
    word: 'HULK',
    name: '绿巨人型',
    portrait: '独立胆大但敏感，说急就急',
    tags: ['暴躁', '敏感'],
    advice: '别硬碰硬，顺着毛捋',
  },
  '0000': {
    word: 'TREE',
    name: '一棵树型',
    portrait: '岁月静好，长在地上就不动了',
    tags: ['佛系', '岁月静好'],
    advice: '保持现状，它很满意',
  },
  '0001': {
    word: 'SLEEP',
    name: '睡不醒选手',
    portrait: '能睡且易焦虑，睡觉是避风港',
    tags: ['睡神', '玻璃心'],
    advice: '睡眠勿扰，焦虑时安静陪伴',
  },
})

export function getMbtiResultType(bitKey) {
  return MBTI_RESULT_TYPES[bitKey] || null
}
