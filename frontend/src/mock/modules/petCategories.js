function createSecondLevel(parentId, entries) {
  return entries.map((entry, index) => {
    const definition =
      typeof entry === 'string' ? { name: entry } : entry
    const id = `${parentId}-${index + 1}`

    return {
      id,
      parentId,
      level: 2,
      name: definition.name,
      aliases: definition.aliases || [],
      enabled: definition.enabled ?? true,
    }
  })
}

function createFirstLevel(id, name, entries, enabled = true) {
  return {
    id,
    code: id,
    parentId: '',
    level: 1,
    name,
    aliases: [],
    enabled,
    children: createSecondLevel(id, entries),
  }
}

// Mock 只模拟后端分类树；正式分类由后端维护，前端不把这份数据当静态选项。
// 内容事实源：backend/docs/2026/宠物分类.md，落库脚本
// backend/sql/pets-me-community-pet-categories.sql。一级 id、二级 id（一级 id-序号）、
// 别名和启停必须与该脚本逐一对应；改这里必须同步改脚本。
export const MOCK_PET_CATEGORY_TREE = [
  createFirstLevel('cat', '猫咪', [
    '狸花猫',
    { name: '橘猫', aliases: ['大橘'] },
    '奶牛猫',
    '三花猫',
    '简州猫',
    '雀猫',
    '黑猫',
    '白猫',
    '玳瑁猫',
    '山东狮子猫',
    { name: '英国短毛猫', aliases: ['英短'] },
    { name: '美国短毛猫', aliases: ['美短'] },
    '布偶猫',
    '暹罗猫',
    '缅因猫',
    '波斯猫',
    { name: '异国短毛猫', aliases: ['加菲猫'] },
    '金吉拉',
    { name: '斯芬克斯猫', aliases: ['无毛猫'] },
    '德文卷毛猫',
    { name: '曼基康矮脚猫', aliases: ['米努特'] },
    '苏格兰折耳猫',
    '俄罗斯蓝猫',
    '孟加拉豹猫',
    '阿比西尼亚猫',
    '挪威森林猫',
    '西伯利亚森林猫',
    '伯曼猫',
    '其他猫咪',
  ]),
  createFirstLevel('dog', '狗狗', [
    '中华田园犬',
    { name: '贵宾犬', aliases: ['泰迪'] },
    '比熊犬',
    '柯基犬',
    '金毛寻回犬',
    '拉布拉多',
    '哈士奇',
    '阿拉斯加',
    '萨摩耶',
    { name: '边境牧羊犬', aliases: ['边牧'] },
    { name: '德国牧羊犬', aliases: ['德牧'] },
    '杜宾犬',
    '雪纳瑞',
    '博美犬',
    '柴犬',
    '秋田犬',
    '巴哥犬',
    { name: '法国斗牛犬', aliases: ['法斗'] },
    { name: '英国斗牛犬', aliases: ['英斗'] },
    '吉娃娃',
    '约克夏梗',
    '马尔济斯',
    '西高地白梗',
    '比格犬',
    '罗威纳',
    '松狮犬',
    { name: '大麦町', aliases: ['斑点狗'] },
    '蝴蝶犬',
    { name: '迷你杜宾犬', aliases: ['小鹿犬'] },
    '其他狗狗',
  ]),
  createFirstLevel('rabbit', '兔子', [
    '垂耳兔',
    '侏儒兔',
    '安哥拉兔',
    '道奇兔',
    { name: '狮子兔', aliases: ['猫猫兔'] },
    '其他兔子',
  ]),
  createFirstLevel('rodent', '仓鼠及啮齿', [
    '金丝熊',
    '三线仓鼠',
    '一线仓鼠',
    '公婆仓鼠',
    '花枝鼠',
    '其他小宠',
  ]),
  createFirstLevel('chinchilla-guinea-pig', '龙猫与豚鼠', [
    '龙猫',
    { name: '荷兰猪', aliases: ['豚鼠'] },
    '其他',
  ]),
  createFirstLevel('bird', '鸟类', [
    '虎皮鹦鹉',
    '玄凤鹦鹉',
    '牡丹鹦鹉',
    '文鸟',
    '珍珠鸟',
    '其他鸟类',
  ]),
  createFirstLevel('reptile', '爬宠', [
    '豹纹守宫',
    '睫角守宫',
    '鬃狮蜥',
    '玉米蛇',
    { name: '球蟒', enabled: false },
    '加州王蛇',
    '牛奶蛇',
    '猪鼻蛇',
    '绿树蟒',
    '巴西龟',
    '草龟',
    '角蛙',
    '其他爬宠',
  ]),
  createFirstLevel('aquatic', '水族', [
    '金鱼',
    '锦鲤',
    '斗鱼',
    '孔雀鱼',
    '灯科鱼',
    '其他观赏鱼',
  ]),
  createFirstLevel('exotic', '其他异宠', [
    '蜜袋鼯',
    { name: '宠物貂', aliases: ['雪貂'] },
    '刺猬',
    '其他异宠',
  ]),
  createFirstLevel(
    'large-wildcat',
    '猛兽',
    [
      '老虎',
      '狮子',
      '猎豹',
      '雪豹',
      '花豹',
      '美洲豹',
      '其他猛兽',
    ].map(name => ({ name, enabled: false })),
    false,
  ),
]

const SECOND_LEVEL_INDEX = new Map(
  MOCK_PET_CATEGORY_TREE.flatMap(firstLevel =>
    firstLevel.children.map(secondLevel => [
      secondLevel.id,
      {
        ...secondLevel,
        firstLevel: {
          id: firstLevel.id,
          code: firstLevel.code,
          name: firstLevel.name,
          enabled: firstLevel.enabled,
        },
      },
    ]),
  ),
)

export function findMockPetCategory(categoryId) {
  return SECOND_LEVEL_INDEX.get(categoryId) || null
}
import {
  throwIfMockError,
  waitForMock,
} from '../helpers.js'


export async function mockFetchPetCategories() {
  await waitForMock()
  throwIfMockError('Mock 宠物分类加载失败')
  return JSON.parse(JSON.stringify(MOCK_PET_CATEGORY_TREE))
}
