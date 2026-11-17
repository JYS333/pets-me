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

// 16 型文案唯一事实源：backend/docs/2026/宠物MBTI-16型结果.md。
// bitKey 维度顺序 E/A/B/N，1 = 活跃/粘人/胆大/敏感，与数据库 mbti_types.bit_key 一致；
// 修改文案必须同步 sql/pets-me-community-mbti-data.sql，否则前后端展示会分叉。
export const MBTI_RESULT_TYPES = Object.freeze({
  '1110': {
    word: 'GOGO',
    name: '永动小马达',
    portrait: '精力爆棚还粘人胆大，完美陪伴型',
    tags: ['运动健将', '社牛', '心态王者'],
    advice: '每天充分消耗精力，益智玩具防拆家',
  },
  '1111': {
    word: 'ZOOM',
    name: '脱缰风火轮',
    portrait: '疯起来一阵风，但玻璃心说炸就炸',
    tags: ['闪电侠', '敏感体质'],
    advice: '作息规律，避免突然惊吓',
  },
  '1100': {
    word: 'SHADOW',
    name: '跟脚小尾巴',
    portrait: '对主人无限热情，对外秒怂的"窝里横"',
    tags: ['亲熟人社恐', '贴身保镖'],
    advice: '陌生人来访给它留退路，别强迫营业',
  },
  '1101': {
    word: 'DRAMA',
    name: '一惊一乍戏精',
    portrait: '粘人好动又胆小敏感，全是戏',
    tags: ['戏精', '粘人精'],
    advice: '环境稳定，多安抚少吓唬',
  },
  '1010': {
    word: 'BOSS',
    name: '探险小队长',
    portrait: '独立胆大又稳，自己巡自己的逻',
    tags: ['独立', '领导范'],
    advice: '给足探索空间，外出牵好绳',
  },
  '1011': {
    word: 'SNEAK',
    name: '鬼鬼祟祟拆家贼',
    portrait: '胆大但神经质，独来独往还偷感重',
    tags: ['神偷', '独行侠'],
    advice: '贵重物品收好，精力要消耗',
  },
  '1000': {
    word: 'SOLO',
    name: '自娱自乐玩家',
    portrait: '精力用来跟自己玩，不黏不惹事',
    tags: ['独立游戏宅', '安静'],
    advice: '主动陪玩，它也需要互动',
  },
  '1001': {
    word: 'GHOST',
    name: '社恐阿飘',
    portrait: '人一多就消失，响动就弹飞',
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
    word: 'BABY',
    name: '娇气小宝宝',
    portrait: '粘人胆大但娇气，风吹草动要安慰',
    tags: ['妈宝', '娇气包'],
    advice: '温柔以待，避免呵斥',
  },
  '0100': {
    word: 'PILLOW',
    name: '人形抱枕',
    portrait: '安静粘人但怂，只对你敞开心扉',
    tags: ['专属抱枕', '窝里亲'],
    advice: '它是你的专属抱枕，外出没自信别硬来',
  },
  '0101': {
    word: 'HOME',
    name: '只恋家的胆小鬼',
    portrait: '粘人又极度恋家敏感，出门即地狱',
    tags: ['恋家', '高需求'],
    advice: '减少外出，家里布置安全感角落',
  },
  '0010': {
    word: 'JUDGE',
    name: '高冷观察员',
    portrait: '独立胆大且稳，居高临下审视一切',
    tags: ['高冷', '审视'],
    advice: '尊重边界，它自有节奏',
  },
  '0011': {
    word: 'GRUMP',
    name: '一点就着老哥',
    portrait: '独立胆大但敏感，说急就急',
    tags: ['暴躁', '敏感'],
    advice: '别硬碰硬，顺着毛捋',
  },
  '0000': {
    word: 'REST',
    name: '一块猫饼',
    portrait: '岁月静好，日常就是安静地待着',
    tags: ['猫饼', '佛系'],
    advice: '保持现状，它很满意',
  },
  '0001': {
    word: 'SLEEP',
    name: '睡不醒选手',
    portrait: '能睡且易焦虑，睡觉是避风港',
    tags: ['睡神', '玻璃心'],
    advice: '睡眠勿扰，焦虑时陪伴',
  },
})

export function getMbtiResultType(bitKey) {
  return MBTI_RESULT_TYPES[bitKey] || null
}
