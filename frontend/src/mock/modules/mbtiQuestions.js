import {
  throwIfMockError,
  waitForMock,
} from '../helpers.js'

function question(
  id,
  species,
  dimension,
  text,
  highText,
  lowText,
  isTiebreaker = false,
) {
  return {
    id,
    species,
    dimension,
    question: text,
    options: [
      { key: 'a', pole: 'high', text: highText },
      { key: 'b', pole: 'low', text: lowText },
    ],
    isTiebreaker,
    enabled: true,
  }
}

// 猫、狗基础题各 32 道，另有每维一道决胜题；正式版本由后端返回。
// 内容事实源：backend/docs/2026/宠物MBTI-题库与计分规则.md，落库脚本
// backend/sql/pets-me-community-mbti-data.sql；题干与选项文案必须与该脚本逐题一致。
export const MBTI_QUESTION_BANK = [
  question('EC1', 'cat', 'E', '凌晨五点它通常在干嘛', '跑酷或嚎叫', '一起睡着'),
  question('EC2', 'cat', 'E', '逗猫棒挥动时', '立刻扑上来疯狂输出', '抬眼看下，继续躺着'),
  question('EC3', 'cat', 'E', '它主动找你玩闹的频率', '每天五次以上', '一两次都算给面子'),
  question('EC4', 'cat', 'E', '你回家开门瞬间', '冲过来绕脚打转', '原地不动/慢慢晃出来'),
  question('EC5', 'cat', 'E', '家里东西的完好度', '纸巾水杯经常遭殃', '东西都在该在的地方'),
  question('EC6', 'cat', 'E', '晚饭后它的状态', '开启夜间巡航', '进入待机充电模式'),
  question('EC7', 'cat', 'E', '新玩具到家', '当天必玩到秃', '闻闻就走，几天后才碰'),
  question('EC8', 'cat', 'E', '猫抓板的使用情况', '已战损', '接近全新'),
  question('EC0', 'cat', 'E', '逗猫棒连续玩 30 秒后，它还想继续吗', '还想继续', '已经躺了', true),

  question('ED1', 'dog', 'E', '出门遛弯时', '全程往前冲', '走三步歇两步'),
  question('ED2', 'dog', 'E', '你拿起牵引绳的瞬间', '原地起飞转圈', '抬头看看，慢慢起身'),
  question('ED3', 'dog', 'E', '球丢出去', '必捡，还能再来一百次', '看你一眼："你自己丢的"'),
  question('ED4', 'dog', 'E', '家里没人时（看监控）', '巡逻或自己玩玩具', '固定一个睡姿'),
  question('ED5', 'dog', 'E', '路上见到水坑泥坑', '必踩，快乐就完事', '绕着走'),
  question('ED6', 'dog', 'E', '一天里的精力高峰', '随时在线', '只有饭点和遛弯时在线'),
  question('ED7', 'dog', 'E', '爬楼梯', '冲刺上下', '能不爬就不爬'),
  question('ED8', 'dog', 'E', '新玩具到家', '当场玩坏', '基本无感'),
  question('ED0', 'dog', 'E', '连续玩球十分钟后，它还想继续吗', '还要', '趴下喘气', true),

  question('AC1', 'cat', 'A', '你坐沙发上十分钟后', '必来贴贴或趴腿', '保持三米距离'),
  question('AC2', 'cat', 'A', '你上厕所/洗澡关门', '门口嚎叫扒门', '完全没反应'),
  question('AC3', 'cat', 'A', '周末你睡懒觉', '踩脸叫你起床', '陪你睡到中午'),
  question('AC4', 'cat', 'A', '你用电脑/打电话时', '躺键盘/蹭手机', '识相地走开'),
  question('AC5', 'cat', 'A', '出门几天再回家', '连环蹭+跟脚半小时', '看你一眼继续睡'),
  question('AC6', 'cat', 'A', '你伸手摸它', '顺势倒下露肚皮', '躲开或轻咬拒绝'),
  question('AC7', 'cat', 'A', '被抱住的耐受度', '能抱很久还打呼噜', '三秒倒计时挣扎'),
  question('AC8', 'cat', 'A', '睡觉的位置', '贴着你或钻被窝', '自己的窝/高处'),
  question('AC0', 'cat', 'A', '你生病躺一整天，它会怎么做', '来贴贴查看', '无所谓', true),

  question('AD1', 'dog', 'A', '你在家走动', '全程跟随', '各待各的'),
  question('AD2', 'dog', 'A', '你坐下时', '立刻过来贴腿', '趴自己垫子上'),
  question('AD3', 'dog', 'A', '你出门关门的瞬间', '挠门哀嚎', '淡定目送你'),
  question('AD4', 'dog', 'A', '你回家', '扑上来转圈', '摇两下尾巴意思意思'),
  question('AD5', 'dog', 'A', '贴脸抱抱', '来者不拒', '勉强配合一下'),
  question('AD6', 'dog', 'A', '你心情低落躺着', '过来舔你陪你', '没察觉'),
  question('AD7', 'dog', 'A', '你在厨房做饭', '脚边等投喂', '客厅待命'),
  question('AD8', 'dog', 'A', '睡觉', '尽量挨着你', '回自己窝'),
  question('AD0', 'dog', 'A', '你假装哭，它会怎么做', '着急凑过来', '没反应', true),

  question('BC1', 'cat', 'B', '家里来陌生人', '出来围观甚至蹭人', '消失，客人走后才出现'),
  question('BC2', 'cat', 'B', '门口有快递外卖动静', '冲到门口查看', '先躲为敬'),
  question('BC3', 'cat', 'B', '新家具/大件进家', '第一个上去检查', '绕着走，半天才敢靠近'),
  question('BC4', 'cat', 'B', '吸尘器/吹风机启动', '好奇凑近甚至拍打', '一响就逃窜'),
  question('BC5', 'cat', 'B', '外出/去医院路上', '探头探脑看风景', '缩成球发抖'),
  question('BC6', 'cat', 'B', '窗外有鸟/飞虫', '冲过去研究', '无动于衷'),
  question('BC7', 'cat', 'B', '家里有陌生猫的气味', '哈气主动出击', '躲起来生闷气'),
  question('BC8', 'cat', 'B', '天花板上传来怪声', '去找声源', '立即钻被窝'),
  question('BC0', 'cat', 'B', '家里出现有陌生味道的纸箱', '上去嗅探', '避开', true),

  question('BD1', 'dog', 'B', '路上遇到陌生狗', '上去打招呼', '绕开或躲你身后'),
  question('BD2', 'dog', 'B', '遇到体型大几倍的狗', '也敢上去闻', '当场认怂'),
  question('BD3', 'dog', 'B', '打雷/放鞭炮', '该睡睡', '吓得钻角落'),
  question('BD4', 'dog', 'B', '去医院/美容店', '到处闻', '进门就抖'),
  question('BD5', 'dog', 'B', '到陌生环境(新公园)', '兴奋探索', '贴着你不敢动'),
  question('BD6', 'dog', 'B', '透明玻璃桥/新材质地板', '直接走', '不敢下脚'),
  question('BD7', 'dog', 'B', '快递员敲门', '冲去吼', '夹尾巴后退'),
  question('BD8', 'dog', 'B', '家里来小孩', '淡定接受', '躲起来'),
  question('BD0', 'dog', 'B', '见到穿着奇装异服的人', '好奇接近', '后退', true),

  question('NC1', 'cat', 'N', '剪指甲/洗澡', '每次都大战一场', '认命配合'),
  question('NC2', 'cat', 'N', '不小心踩到它', '记仇三天/哈气', '叫一声就完'),
  question('NC3', 'cat', 'N', '饭碗空了', '嚎到你崩溃', '等你发现'),
  question('NC4', 'cat', 'N', '搬家/装修等环境变化', '明显焦虑、不吃不喝', '照吃照睡'),
  question('NC5', 'cat', 'N', '睡觉被打扰', '原地炸毛', '换个地方继续睡'),
  question('NC6', 'cat', 'N', '坐车', '一路哀嚎流口水', '看风景甚至睡着'),
  question('NC7', 'cat', 'N', '家里人大声说话/争执', '躲起来', '没反应'),
  question('NC8', 'cat', 'N', '你换了个新发型/戴帽子', '警觉躲闪', '正常认人'),
  question('NC0', 'cat', 'N', '东西突然掉落发出巨响', '弹起来躲', '看一眼继续', true),

  question('ND1', 'dog', 'N', '剪指甲/修毛', '全程抗拒', '基本能配合'),
  question('ND2', 'dog', 'N', '被踩到尾巴', '嗷一声还记仇', '嗷一声就完'),
  question('ND3', 'dog', 'N', '等饭时', '急得转圈哼唧', '安静等'),
  question('ND4', 'dog', 'N', '环境变化(搬家/寄养)', '焦虑(拆家/绝食)', '适应很快'),
  question('ND5', 'dog', 'N', '你拿钥匙穿外套(不带它)', '焦虑叫', '无感'),
  question('ND6', 'dog', 'N', '坐车', '晕车焦虑', '淡定甚至享受'),
  question('ND7', 'dog', 'N', '被别的狗吼过', '以后绕道走', '不记仇'),
  question('ND8', 'dog', 'N', '你大声批评它', '飞机耳发抖', '摇着尾巴听'),
  question('ND0', 'dog', 'N', '你突然大声喊它名字（非批评）', '飞机耳', '摇尾巴跑来', true),
]

export async function mockFetchMbtiQuestions({ species }) {
  await waitForMock()
  throwIfMockError('Mock MBTI 题库加载失败')
  return JSON.parse(
    JSON.stringify(
      MBTI_QUESTION_BANK.filter(
        item => item.enabled && item.species === species,
      ),
    ),
  )
}
