-- Pets Me 性格测试（MBTI）内容种子 —— schema v3.0，一期特性
--
-- 内容事实源：
--   * 题库与计分规则：backend/docs/2026/宠物MBTI-题库与计分规则.md
--   * 16 型文案：      backend/docs/2026/宠物MBTI-16型结果.md
-- 本脚本只灌数据，不建表；必须先执行 sql/pets-me-community-mbti.sql。
--
-- 内容规模：
--   * 题库 72 题：E/A/B/N 四维 × 猫/狗两物种 × (8 道基础题 + 1 道决胜题)。
--   * 16 型文案：bit_key 覆盖 0000~1111 全部组合，type_code 唯一。
--
-- 约定：
--   * 维度位顺序固定 E/A/B/N；1 = 活跃/粘人/胆大/敏感，0 = 安静/独立/胆小/稳定。
--   * options 固定两项：[{key:a,pole:high,text},{key:b,pole:low,text}]；
--     展示顺序由端上随机打乱，库内顺序只表示极性，不表示推荐。
--   * 决胜题 is_tiebreaker=1、sort_order=99，仅在某一维 2:2 平局时出题。
--   * 题目版本统一 v1；升级题库必须同时提升 version 并在 results 里记录新版本。
--
-- 幂等：主键 UPSERT，可重复执行；题库文案变更请提升 version，直接改行会让
--       历史结果快照（pet_mbti_results.result_json）与新文案对不上。
--
-- 执行顺序：第 4 步，在 sql/pets-me-community-mbti.sql 之后。

SET NAMES utf8mb4;

INSERT INTO `mbti_questions`
  (`id`, `species`, `dimension`, `question`, `options`, `is_tiebreaker`, `enabled`,
   `version`, `sort_order`, `created_by`, `updated_by`)
VALUES
  ('EC1', 'cat', 'E', '凌晨五点它通常在干嘛', '[{"key": "a", "pole": "high", "text": "跑酷或嚎叫"}, {"key": "b", "pole": "low", "text": "一起睡着"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('EC2', 'cat', 'E', '逗猫棒挥动时', '[{"key": "a", "pole": "high", "text": "立刻扑上来疯狂输出"}, {"key": "b", "pole": "low", "text": "抬眼看下，继续躺着"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('EC3', 'cat', 'E', '它主动找你玩闹的频率', '[{"key": "a", "pole": "high", "text": "每天五次以上"}, {"key": "b", "pole": "low", "text": "一两次都算给面子"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('EC4', 'cat', 'E', '你回家开门瞬间', '[{"key": "a", "pole": "high", "text": "冲过来绕脚打转"}, {"key": "b", "pole": "low", "text": "原地不动/慢慢晃出来"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('EC5', 'cat', 'E', '家里东西的完好度', '[{"key": "a", "pole": "high", "text": "纸巾水杯经常遭殃"}, {"key": "b", "pole": "low", "text": "东西都在该在的地方"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('EC6', 'cat', 'E', '晚饭后它的状态', '[{"key": "a", "pole": "high", "text": "开启夜间巡航"}, {"key": "b", "pole": "low", "text": "进入待机充电模式"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('EC7', 'cat', 'E', '新玩具到家', '[{"key": "a", "pole": "high", "text": "当天必玩到秃"}, {"key": "b", "pole": "low", "text": "闻闻就走，几天后才碰"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('EC8', 'cat', 'E', '猫抓板的使用情况', '[{"key": "a", "pole": "high", "text": "已战损"}, {"key": "b", "pole": "low", "text": "接近全新"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('AC1', 'cat', 'A', '你坐沙发上十分钟后', '[{"key": "a", "pole": "high", "text": "必来贴贴或趴腿"}, {"key": "b", "pole": "low", "text": "保持三米距离"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('AC2', 'cat', 'A', '你上厕所/洗澡关门', '[{"key": "a", "pole": "high", "text": "门口嚎叫扒门"}, {"key": "b", "pole": "low", "text": "完全没反应"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('AC3', 'cat', 'A', '周末你睡懒觉', '[{"key": "a", "pole": "high", "text": "踩脸叫你起床"}, {"key": "b", "pole": "low", "text": "陪你睡到中午"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('AC4', 'cat', 'A', '你用电脑/打电话时', '[{"key": "a", "pole": "high", "text": "躺键盘/蹭手机"}, {"key": "b", "pole": "low", "text": "识相地走开"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('AC5', 'cat', 'A', '出门几天再回家', '[{"key": "a", "pole": "high", "text": "连环蹭+跟脚半小时"}, {"key": "b", "pole": "low", "text": "看你一眼继续睡"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('AC6', 'cat', 'A', '你伸手摸它', '[{"key": "a", "pole": "high", "text": "顺势倒下露肚皮"}, {"key": "b", "pole": "low", "text": "躲开或轻咬拒绝"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('AC7', 'cat', 'A', '被抱住的耐受度', '[{"key": "a", "pole": "high", "text": "能抱很久还打呼噜"}, {"key": "b", "pole": "low", "text": "三秒倒计时挣扎"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('AC8', 'cat', 'A', '睡觉的位置', '[{"key": "a", "pole": "high", "text": "贴着你或钻被窝"}, {"key": "b", "pole": "low", "text": "自己的窝/高处"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('BC1', 'cat', 'B', '家里来陌生人', '[{"key": "a", "pole": "high", "text": "出来围观甚至蹭人"}, {"key": "b", "pole": "low", "text": "消失，客人走后才出现"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('BC2', 'cat', 'B', '门口有快递外卖动静', '[{"key": "a", "pole": "high", "text": "冲到门口查看"}, {"key": "b", "pole": "low", "text": "先躲为敬"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('BC3', 'cat', 'B', '新家具/大件进家', '[{"key": "a", "pole": "high", "text": "第一个上去检查"}, {"key": "b", "pole": "low", "text": "绕着走，半天才敢靠近"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('BC4', 'cat', 'B', '吸尘器/吹风机启动', '[{"key": "a", "pole": "high", "text": "好奇凑近甚至拍打"}, {"key": "b", "pole": "low", "text": "一响就逃窜"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('BC5', 'cat', 'B', '外出/去医院路上', '[{"key": "a", "pole": "high", "text": "探头探脑看风景"}, {"key": "b", "pole": "low", "text": "缩成球发抖"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('BC6', 'cat', 'B', '窗外有鸟/飞虫', '[{"key": "a", "pole": "high", "text": "冲过去研究"}, {"key": "b", "pole": "low", "text": "无动于衷"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('BC7', 'cat', 'B', '家里有陌生猫的气味', '[{"key": "a", "pole": "high", "text": "哈气主动出击"}, {"key": "b", "pole": "low", "text": "躲起来生闷气"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('BC8', 'cat', 'B', '天花板上传来怪声', '[{"key": "a", "pole": "high", "text": "去找声源"}, {"key": "b", "pole": "low", "text": "立即钻被窝"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('NC1', 'cat', 'N', '剪指甲/洗澡', '[{"key": "a", "pole": "high", "text": "每次都大战一场"}, {"key": "b", "pole": "low", "text": "认命配合"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('NC2', 'cat', 'N', '不小心踩到它', '[{"key": "a", "pole": "high", "text": "记仇三天/哈气"}, {"key": "b", "pole": "low", "text": "叫一声就完"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('NC3', 'cat', 'N', '饭碗空了', '[{"key": "a", "pole": "high", "text": "嚎到你崩溃"}, {"key": "b", "pole": "low", "text": "等你发现"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('NC4', 'cat', 'N', '搬家/装修等环境变化', '[{"key": "a", "pole": "high", "text": "明显焦虑、不吃不喝"}, {"key": "b", "pole": "low", "text": "照吃照睡"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('NC5', 'cat', 'N', '睡觉被打扰', '[{"key": "a", "pole": "high", "text": "原地炸毛"}, {"key": "b", "pole": "low", "text": "换个地方继续睡"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('NC6', 'cat', 'N', '坐车', '[{"key": "a", "pole": "high", "text": "一路哀嚎流口水"}, {"key": "b", "pole": "low", "text": "看风景甚至睡着"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('NC7', 'cat', 'N', '家里人大声说话/争执', '[{"key": "a", "pole": "high", "text": "躲起来"}, {"key": "b", "pole": "low", "text": "没反应"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('NC8', 'cat', 'N', '你换了个新发型/戴帽子', '[{"key": "a", "pole": "high", "text": "警觉躲闪"}, {"key": "b", "pole": "low", "text": "正常认人"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('ED1', 'dog', 'E', '出门遛弯时', '[{"key": "a", "pole": "high", "text": "全程往前冲"}, {"key": "b", "pole": "low", "text": "走三步歇两步"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('ED2', 'dog', 'E', '你拿起牵引绳的瞬间', '[{"key": "a", "pole": "high", "text": "原地起飞转圈"}, {"key": "b", "pole": "low", "text": "抬头看看，慢慢起身"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('ED3', 'dog', 'E', '球丢出去', '[{"key": "a", "pole": "high", "text": "必捡，还能再来一百次"}, {"key": "b", "pole": "low", "text": "看你一眼：\\"你自己丢的\\""}]', 0, 1, 'v1', 3, NULL, NULL),
  ('ED4', 'dog', 'E', '家里没人时（看监控）', '[{"key": "a", "pole": "high", "text": "巡逻或自己玩玩具"}, {"key": "b", "pole": "low", "text": "固定一个睡姿"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('ED5', 'dog', 'E', '路上见到水坑泥坑', '[{"key": "a", "pole": "high", "text": "必踩，快乐就完事"}, {"key": "b", "pole": "low", "text": "绕着走"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('ED6', 'dog', 'E', '一天里的精力高峰', '[{"key": "a", "pole": "high", "text": "随时在线"}, {"key": "b", "pole": "low", "text": "只有饭点和遛弯时在线"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('ED7', 'dog', 'E', '爬楼梯', '[{"key": "a", "pole": "high", "text": "冲刺上下"}, {"key": "b", "pole": "low", "text": "能不爬就不爬"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('ED8', 'dog', 'E', '新玩具到家', '[{"key": "a", "pole": "high", "text": "当场玩坏"}, {"key": "b", "pole": "low", "text": "基本无感"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('AD1', 'dog', 'A', '你在家走动', '[{"key": "a", "pole": "high", "text": "全程跟随"}, {"key": "b", "pole": "low", "text": "各待各的"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('AD2', 'dog', 'A', '你坐下时', '[{"key": "a", "pole": "high", "text": "立刻过来贴腿"}, {"key": "b", "pole": "low", "text": "趴自己垫子上"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('AD3', 'dog', 'A', '你出门关门的瞬间', '[{"key": "a", "pole": "high", "text": "挠门哀嚎"}, {"key": "b", "pole": "low", "text": "淡定目送你"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('AD4', 'dog', 'A', '你回家', '[{"key": "a", "pole": "high", "text": "扑上来转圈"}, {"key": "b", "pole": "low", "text": "摇两下尾巴意思意思"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('AD5', 'dog', 'A', '贴脸抱抱', '[{"key": "a", "pole": "high", "text": "来者不拒"}, {"key": "b", "pole": "low", "text": "勉强配合一下"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('AD6', 'dog', 'A', '你心情低落躺着', '[{"key": "a", "pole": "high", "text": "过来舔你陪你"}, {"key": "b", "pole": "low", "text": "没察觉"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('AD7', 'dog', 'A', '你在厨房做饭', '[{"key": "a", "pole": "high", "text": "脚边等投喂"}, {"key": "b", "pole": "low", "text": "客厅待命"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('AD8', 'dog', 'A', '睡觉', '[{"key": "a", "pole": "high", "text": "尽量挨着你"}, {"key": "b", "pole": "low", "text": "回自己窝"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('BD1', 'dog', 'B', '路上遇到陌生狗', '[{"key": "a", "pole": "high", "text": "上去打招呼"}, {"key": "b", "pole": "low", "text": "绕开或躲你身后"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('BD2', 'dog', 'B', '遇到体型大几倍的狗', '[{"key": "a", "pole": "high", "text": "也敢上去闻"}, {"key": "b", "pole": "low", "text": "当场认怂"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('BD3', 'dog', 'B', '打雷/放鞭炮', '[{"key": "a", "pole": "high", "text": "该睡睡"}, {"key": "b", "pole": "low", "text": "吓得钻角落"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('BD4', 'dog', 'B', '去医院/美容店', '[{"key": "a", "pole": "high", "text": "到处闻"}, {"key": "b", "pole": "low", "text": "进门就抖"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('BD5', 'dog', 'B', '到陌生环境(新公园)', '[{"key": "a", "pole": "high", "text": "兴奋探索"}, {"key": "b", "pole": "low", "text": "贴着你不敢动"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('BD6', 'dog', 'B', '透明玻璃桥/新材质地板', '[{"key": "a", "pole": "high", "text": "直接走"}, {"key": "b", "pole": "low", "text": "不敢下脚"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('BD7', 'dog', 'B', '快递员敲门', '[{"key": "a", "pole": "high", "text": "冲去吼"}, {"key": "b", "pole": "low", "text": "夹尾巴后退"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('BD8', 'dog', 'B', '家里来小孩', '[{"key": "a", "pole": "high", "text": "淡定接受"}, {"key": "b", "pole": "low", "text": "躲起来"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('ND1', 'dog', 'N', '剪指甲/修毛', '[{"key": "a", "pole": "high", "text": "全程抗拒"}, {"key": "b", "pole": "low", "text": "基本能配合"}]', 0, 1, 'v1', 1, NULL, NULL),
  ('ND2', 'dog', 'N', '被踩到尾巴', '[{"key": "a", "pole": "high", "text": "嗷一声还记仇"}, {"key": "b", "pole": "low", "text": "嗷一声就完"}]', 0, 1, 'v1', 2, NULL, NULL),
  ('ND3', 'dog', 'N', '等饭时', '[{"key": "a", "pole": "high", "text": "急得转圈哼唧"}, {"key": "b", "pole": "low", "text": "安静等"}]', 0, 1, 'v1', 3, NULL, NULL),
  ('ND4', 'dog', 'N', '环境变化(搬家/寄养)', '[{"key": "a", "pole": "high", "text": "焦虑(拆家/绝食)"}, {"key": "b", "pole": "low", "text": "适应很快"}]', 0, 1, 'v1', 4, NULL, NULL),
  ('ND5', 'dog', 'N', '你拿钥匙穿外套(不带它)', '[{"key": "a", "pole": "high", "text": "焦虑叫"}, {"key": "b", "pole": "low", "text": "无感"}]', 0, 1, 'v1', 5, NULL, NULL),
  ('ND6', 'dog', 'N', '坐车', '[{"key": "a", "pole": "high", "text": "晕车焦虑"}, {"key": "b", "pole": "low", "text": "淡定甚至享受"}]', 0, 1, 'v1', 6, NULL, NULL),
  ('ND7', 'dog', 'N', '被别的狗吼过', '[{"key": "a", "pole": "high", "text": "以后绕道走"}, {"key": "b", "pole": "low", "text": "不记仇"}]', 0, 1, 'v1', 7, NULL, NULL),
  ('ND8', 'dog', 'N', '你大声批评它', '[{"key": "a", "pole": "high", "text": "飞机耳发抖"}, {"key": "b", "pole": "low", "text": "摇着尾巴听"}]', 0, 1, 'v1', 8, NULL, NULL),
  ('EC0', 'cat', 'E', '逗猫棒连续玩 30 秒后，它还想继续吗', '[{"key": "a", "pole": "high", "text": "还想继续"}, {"key": "b", "pole": "low", "text": "已经躺了"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('ED0', 'dog', 'E', '连续玩球十分钟后，它还想继续吗', '[{"key": "a", "pole": "high", "text": "还要"}, {"key": "b", "pole": "low", "text": "趴下喘气"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('AC0', 'cat', 'A', '你生病躺一整天，它会怎么做', '[{"key": "a", "pole": "high", "text": "来贴贴查看"}, {"key": "b", "pole": "low", "text": "无所谓"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('AD0', 'dog', 'A', '你假装哭，它会怎么做', '[{"key": "a", "pole": "high", "text": "着急凑过来"}, {"key": "b", "pole": "low", "text": "没反应"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('BC0', 'cat', 'B', '家里出现有陌生味道的纸箱，它会', '[{"key": "a", "pole": "high", "text": "上去嗅探"}, {"key": "b", "pole": "low", "text": "避开"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('BD0', 'dog', 'B', '见到穿着奇装异服的人，它会', '[{"key": "a", "pole": "high", "text": "好奇接近"}, {"key": "b", "pole": "low", "text": "后退"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('NC0', 'cat', 'N', '东西突然掉落发出巨响，它会', '[{"key": "a", "pole": "high", "text": "弹起来躲"}, {"key": "b", "pole": "low", "text": "看一眼继续"}]', 1, 1, 'v1', 99, NULL, NULL),
  ('ND0', 'dog', 'N', '你突然大声喊它名字（非批评），它会', '[{"key": "a", "pole": "high", "text": "飞机耳"}, {"key": "b", "pole": "low", "text": "摇尾巴跑来"}]', 1, 1, 'v1', 99, NULL, NULL)
ON DUPLICATE KEY UPDATE
  `species` = VALUES(`species`),
  `dimension` = VALUES(`dimension`),
  `question` = VALUES(`question`),
  `options` = VALUES(`options`),
  `is_tiebreaker` = VALUES(`is_tiebreaker`),
  `enabled` = VALUES(`enabled`),
  `version` = VALUES(`version`),
  `sort_order` = VALUES(`sort_order`);

INSERT INTO `mbti_types`
  (`bit_key`, `type_code`, `type_name`, `portrait`, `tags`, `advice`, `version`,
   `enabled`, `sort_order`, `created_by`, `updated_by`)
VALUES
  ('1110', 'GOGO', '永动小马达', '精力爆棚还粘人胆大，完美陪伴型', '["运动健将", "社牛", "心态王者"]', '每天充分消耗精力，益智玩具防拆家', 'v1', 1, 1, NULL, NULL),
  ('1111', 'ZOOM', '脱缰风火轮', '疯起来一阵风，但玻璃心说炸就炸', '["闪电侠", "敏感体质"]', '作息规律，避免突然惊吓', 'v1', 1, 2, NULL, NULL),
  ('1100', 'SHADOW', '跟脚小尾巴', '对主人无限热情，对外秒怂的"窝里横"', '["亲熟人社恐", "贴身保镖"]', '陌生人来访给它留退路，别强迫营业', 'v1', 1, 3, NULL, NULL),
  ('1101', 'DRAMA', '一惊一乍戏精', '粘人好动又胆小敏感，全是戏', '["戏精", "粘人精"]', '环境稳定，多安抚少吓唬', 'v1', 1, 4, NULL, NULL),
  ('1010', 'BOSS', '探险小队长', '独立胆大又稳，自己巡自己的逻', '["独立", "领导范"]', '给足探索空间，外出牵好绳', 'v1', 1, 5, NULL, NULL),
  ('1011', 'SNEAK', '鬼鬼祟祟拆家贼', '胆大但神经质，独来独往还偷感重', '["神偷", "独行侠"]', '贵重物品收好，精力要消耗', 'v1', 1, 6, NULL, NULL),
  ('1000', 'SOLO', '自娱自乐玩家', '精力用来跟自己玩，不黏不惹事', '["独立游戏宅", "安静"]', '主动陪玩，它也需要互动', 'v1', 1, 7, NULL, NULL),
  ('1001', 'GHOST', '社恐阿飘', '人一多就消失，响动就弹飞', '["隐形猫", "玻璃心"]', '减少应激源，躲藏处必备', 'v1', 1, 8, NULL, NULL),
  ('0110', 'ANGEL', '人间小天使', '淡定粘人胆大，完美伴侣', '["天使", "梦中情猫"]', '没啥建议，好好珍惜', 'v1', 1, 9, NULL, NULL),
  ('0111', 'BABY', '娇气小宝宝', '粘人胆大但娇气，风吹草动要安慰', '["妈宝", "娇气包"]', '温柔以待，避免呵斥', 'v1', 1, 10, NULL, NULL),
  ('0100', 'PILLOW', '人形抱枕', '安静粘人但怂，只对你敞开心扉', '["专属抱枕", "窝里亲"]', '它是你的专属抱枕，外出没自信别硬来', 'v1', 1, 11, NULL, NULL),
  ('0101', 'HOME', '只恋家的胆小鬼', '粘人又极度恋家敏感，出门即地狱', '["恋家", "高需求"]', '减少外出，家里布置安全感角落', 'v1', 1, 12, NULL, NULL),
  ('0010', 'JUDGE', '高冷观察员', '独立胆大且稳，居高临下审视一切', '["高冷", "审视"]', '尊重边界，它自有节奏', 'v1', 1, 13, NULL, NULL),
  ('0011', 'GRUMP', '一点就着老哥', '独立胆大但敏感，说急就急', '["暴躁", "敏感"]', '别硬碰硬，顺着毛捋', 'v1', 1, 14, NULL, NULL),
  ('0000', 'REST', '一块猫饼', '岁月静好，日常就是安静地待着', '["猫饼", "佛系"]', '保持现状，它很满意', 'v1', 1, 15, NULL, NULL),
  ('0001', 'SLEEP', '睡不醒选手', '能睡且易焦虑，睡觉是避风港', '["睡神", "玻璃心"]', '睡眠勿扰，焦虑时陪伴', 'v1', 1, 16, NULL, NULL)
ON DUPLICATE KEY UPDATE
  `type_code` = VALUES(`type_code`),
  `type_name` = VALUES(`type_name`),
  `portrait` = VALUES(`portrait`),
  `tags` = VALUES(`tags`),
  `advice` = VALUES(`advice`),
  `version` = VALUES(`version`),
  `enabled` = VALUES(`enabled`),
  `sort_order` = VALUES(`sort_order`);
