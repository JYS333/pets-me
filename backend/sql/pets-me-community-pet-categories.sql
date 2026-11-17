-- Pets Me 宠物一二级分类种子数据（schema v3.0，2026-11-17）
--
-- 内容来源：backend/docs/2026/宠物分类.md（该文档声明“括号内别名入库时存 alias 字段”）。
-- 内容规模：10 个一级分类、110 个二级分类，其中默认启用 102 个。
--
-- 约定：
--   * 一级分类 id/code 使用稳定英文标识（cat/dog/rabbit/rodent/chinchilla-guinea-pig/
--     bird/reptile/aquatic/exotic/large-wildcat），小程序 MBTI 只认 cat/dog 两个一级分类。
--   * 二级分类 id 为「一级 id-序号」（cat-1 ...），与前端 Mock 分类树一致；
--     调整展示顺序只改 sort_order，不重排 id，避免 pets.category_id 语义漂移。
--   * aliases 存搜索别名 JSON 数组；文档括号内的别名一律落在这里，name 只放规范名。
--   * enabled=0 的合规项：猛兽一级分类及其 7 个二级分类全部默认关闭；
--     球蟒（CITES 附录物种）默认关闭。后台可按需开启，小程序审核期不得开启。
--   * 每个一级分类都保留「其他」兜底行，保证找不到品种时不流失。
--
-- 幂等：以主键 id 做 UPSERT，可重复执行；下线品种请改 enabled=0，不要删除行，
--       否则 pets.category_id 会指向不存在的分类（数据库不建外键）。
--
-- 执行顺序：第 5 步，在 sql/pets-me-community.sql 与 MBTI 脚本之后。
--   1. sql/pets-me-front-auth.sql
--   2. sql/pets-me-community.sql
--   3. sql/pets-me-community-mbti.sql
--   4. sql/pets-me-community-mbti-data.sql
--   5. sql/pets-me-community-pet-categories.sql  本文件
--   6. sql/pets-me-community-dicts.sql
--   7. sql/pets-me-community-menus.sql
--   8. sql/pets-me-community-jobs.sql

SET NAMES utf8mb4;

INSERT INTO `pm_pet_category`
  (`id`, `parent_id`, `level`, `code`, `name`, `aliases`, `enabled`, `sort_order`,
   `created_by`, `updated_by`)
VALUES
  ('cat', '', 1, 'cat', '猫咪', NULL, 1, 1, NULL, NULL),
  ('cat-1', 'cat', 2, 'cat-1', '狸花猫', NULL, 1, 1, NULL, NULL),
  ('cat-2', 'cat', 2, 'cat-2', '橘猫', JSON_ARRAY('大橘'), 1, 2, NULL, NULL),
  ('cat-3', 'cat', 2, 'cat-3', '奶牛猫', NULL, 1, 3, NULL, NULL),
  ('cat-4', 'cat', 2, 'cat-4', '三花猫', NULL, 1, 4, NULL, NULL),
  ('cat-5', 'cat', 2, 'cat-5', '简州猫', NULL, 1, 5, NULL, NULL),
  ('cat-6', 'cat', 2, 'cat-6', '雀猫', NULL, 1, 6, NULL, NULL),
  ('cat-7', 'cat', 2, 'cat-7', '黑猫', NULL, 1, 7, NULL, NULL),
  ('cat-8', 'cat', 2, 'cat-8', '白猫', NULL, 1, 8, NULL, NULL),
  ('cat-9', 'cat', 2, 'cat-9', '玳瑁猫', NULL, 1, 9, NULL, NULL),
  ('cat-10', 'cat', 2, 'cat-10', '山东狮子猫', NULL, 1, 10, NULL, NULL),
  ('cat-11', 'cat', 2, 'cat-11', '英国短毛猫', JSON_ARRAY('英短'), 1, 11, NULL, NULL),
  ('cat-12', 'cat', 2, 'cat-12', '美国短毛猫', JSON_ARRAY('美短'), 1, 12, NULL, NULL),
  ('cat-13', 'cat', 2, 'cat-13', '布偶猫', NULL, 1, 13, NULL, NULL),
  ('cat-14', 'cat', 2, 'cat-14', '暹罗猫', NULL, 1, 14, NULL, NULL),
  ('cat-15', 'cat', 2, 'cat-15', '缅因猫', NULL, 1, 15, NULL, NULL),
  ('cat-16', 'cat', 2, 'cat-16', '波斯猫', NULL, 1, 16, NULL, NULL),
  ('cat-17', 'cat', 2, 'cat-17', '异国短毛猫', JSON_ARRAY('加菲猫'), 1, 17, NULL, NULL),
  ('cat-18', 'cat', 2, 'cat-18', '金吉拉', NULL, 1, 18, NULL, NULL),
  ('cat-19', 'cat', 2, 'cat-19', '斯芬克斯猫', JSON_ARRAY('无毛猫'), 1, 19, NULL, NULL),
  ('cat-20', 'cat', 2, 'cat-20', '德文卷毛猫', NULL, 1, 20, NULL, NULL),
  ('cat-21', 'cat', 2, 'cat-21', '曼基康矮脚猫', JSON_ARRAY('米努特'), 1, 21, NULL, NULL),
  ('cat-22', 'cat', 2, 'cat-22', '苏格兰折耳猫', NULL, 1, 22, NULL, NULL),
  ('cat-23', 'cat', 2, 'cat-23', '俄罗斯蓝猫', NULL, 1, 23, NULL, NULL),
  ('cat-24', 'cat', 2, 'cat-24', '孟加拉豹猫', NULL, 1, 24, NULL, NULL),
  ('cat-25', 'cat', 2, 'cat-25', '阿比西尼亚猫', NULL, 1, 25, NULL, NULL),
  ('cat-26', 'cat', 2, 'cat-26', '挪威森林猫', NULL, 1, 26, NULL, NULL),
  ('cat-27', 'cat', 2, 'cat-27', '西伯利亚森林猫', NULL, 1, 27, NULL, NULL),
  ('cat-28', 'cat', 2, 'cat-28', '伯曼猫', NULL, 1, 28, NULL, NULL),
  ('cat-29', 'cat', 2, 'cat-29', '其他猫咪', NULL, 1, 29, NULL, NULL),
  ('dog', '', 1, 'dog', '狗狗', NULL, 1, 2, NULL, NULL),
  ('dog-1', 'dog', 2, 'dog-1', '中华田园犬', NULL, 1, 1, NULL, NULL),
  ('dog-2', 'dog', 2, 'dog-2', '贵宾犬', JSON_ARRAY('泰迪'), 1, 2, NULL, NULL),
  ('dog-3', 'dog', 2, 'dog-3', '比熊犬', NULL, 1, 3, NULL, NULL),
  ('dog-4', 'dog', 2, 'dog-4', '柯基犬', NULL, 1, 4, NULL, NULL),
  ('dog-5', 'dog', 2, 'dog-5', '金毛寻回犬', NULL, 1, 5, NULL, NULL),
  ('dog-6', 'dog', 2, 'dog-6', '拉布拉多', NULL, 1, 6, NULL, NULL),
  ('dog-7', 'dog', 2, 'dog-7', '哈士奇', NULL, 1, 7, NULL, NULL),
  ('dog-8', 'dog', 2, 'dog-8', '阿拉斯加', NULL, 1, 8, NULL, NULL),
  ('dog-9', 'dog', 2, 'dog-9', '萨摩耶', NULL, 1, 9, NULL, NULL),
  ('dog-10', 'dog', 2, 'dog-10', '边境牧羊犬', JSON_ARRAY('边牧'), 1, 10, NULL, NULL),
  ('dog-11', 'dog', 2, 'dog-11', '德国牧羊犬', JSON_ARRAY('德牧'), 1, 11, NULL, NULL),
  ('dog-12', 'dog', 2, 'dog-12', '杜宾犬', NULL, 1, 12, NULL, NULL),
  ('dog-13', 'dog', 2, 'dog-13', '雪纳瑞', NULL, 1, 13, NULL, NULL),
  ('dog-14', 'dog', 2, 'dog-14', '博美犬', NULL, 1, 14, NULL, NULL),
  ('dog-15', 'dog', 2, 'dog-15', '柴犬', NULL, 1, 15, NULL, NULL),
  ('dog-16', 'dog', 2, 'dog-16', '秋田犬', NULL, 1, 16, NULL, NULL),
  ('dog-17', 'dog', 2, 'dog-17', '巴哥犬', NULL, 1, 17, NULL, NULL),
  ('dog-18', 'dog', 2, 'dog-18', '法国斗牛犬', JSON_ARRAY('法斗'), 1, 18, NULL, NULL),
  ('dog-19', 'dog', 2, 'dog-19', '英国斗牛犬', JSON_ARRAY('英斗'), 1, 19, NULL, NULL),
  ('dog-20', 'dog', 2, 'dog-20', '吉娃娃', NULL, 1, 20, NULL, NULL),
  ('dog-21', 'dog', 2, 'dog-21', '约克夏梗', NULL, 1, 21, NULL, NULL),
  ('dog-22', 'dog', 2, 'dog-22', '马尔济斯', NULL, 1, 22, NULL, NULL),
  ('dog-23', 'dog', 2, 'dog-23', '西高地白梗', NULL, 1, 23, NULL, NULL),
  ('dog-24', 'dog', 2, 'dog-24', '比格犬', NULL, 1, 24, NULL, NULL),
  ('dog-25', 'dog', 2, 'dog-25', '罗威纳', NULL, 1, 25, NULL, NULL),
  ('dog-26', 'dog', 2, 'dog-26', '松狮犬', NULL, 1, 26, NULL, NULL),
  ('dog-27', 'dog', 2, 'dog-27', '大麦町', JSON_ARRAY('斑点狗'), 1, 27, NULL, NULL),
  ('dog-28', 'dog', 2, 'dog-28', '蝴蝶犬', NULL, 1, 28, NULL, NULL),
  ('dog-29', 'dog', 2, 'dog-29', '迷你杜宾犬', JSON_ARRAY('小鹿犬'), 1, 29, NULL, NULL),
  ('dog-30', 'dog', 2, 'dog-30', '其他狗狗', NULL, 1, 30, NULL, NULL),
  ('rabbit', '', 1, 'rabbit', '兔子', NULL, 1, 3, NULL, NULL),
  ('rabbit-1', 'rabbit', 2, 'rabbit-1', '垂耳兔', NULL, 1, 1, NULL, NULL),
  ('rabbit-2', 'rabbit', 2, 'rabbit-2', '侏儒兔', NULL, 1, 2, NULL, NULL),
  ('rabbit-3', 'rabbit', 2, 'rabbit-3', '安哥拉兔', NULL, 1, 3, NULL, NULL),
  ('rabbit-4', 'rabbit', 2, 'rabbit-4', '道奇兔', NULL, 1, 4, NULL, NULL),
  ('rabbit-5', 'rabbit', 2, 'rabbit-5', '狮子兔', JSON_ARRAY('猫猫兔'), 1, 5, NULL, NULL),
  ('rabbit-6', 'rabbit', 2, 'rabbit-6', '其他兔子', NULL, 1, 6, NULL, NULL),
  ('rodent', '', 1, 'rodent', '仓鼠及啮齿', NULL, 1, 4, NULL, NULL),
  ('rodent-1', 'rodent', 2, 'rodent-1', '金丝熊', NULL, 1, 1, NULL, NULL),
  ('rodent-2', 'rodent', 2, 'rodent-2', '三线仓鼠', NULL, 1, 2, NULL, NULL),
  ('rodent-3', 'rodent', 2, 'rodent-3', '一线仓鼠', NULL, 1, 3, NULL, NULL),
  ('rodent-4', 'rodent', 2, 'rodent-4', '公婆仓鼠', NULL, 1, 4, NULL, NULL),
  ('rodent-5', 'rodent', 2, 'rodent-5', '花枝鼠', NULL, 1, 5, NULL, NULL),
  ('rodent-6', 'rodent', 2, 'rodent-6', '其他小宠', NULL, 1, 6, NULL, NULL),
  ('chinchilla-guinea-pig', '', 1, 'chinchilla-guinea-pig', '龙猫与豚鼠', NULL, 1, 5, NULL, NULL),
  ('chinchilla-guinea-pig-1', 'chinchilla-guinea-pig', 2, 'chinchilla-guinea-pig-1', '龙猫', NULL, 1, 1, NULL, NULL),
  ('chinchilla-guinea-pig-2', 'chinchilla-guinea-pig', 2, 'chinchilla-guinea-pig-2', '荷兰猪', JSON_ARRAY('豚鼠'), 1, 2, NULL, NULL),
  ('chinchilla-guinea-pig-3', 'chinchilla-guinea-pig', 2, 'chinchilla-guinea-pig-3', '其他', NULL, 1, 3, NULL, NULL),
  ('bird', '', 1, 'bird', '鸟类', NULL, 1, 6, NULL, NULL),
  ('bird-1', 'bird', 2, 'bird-1', '虎皮鹦鹉', NULL, 1, 1, NULL, NULL),
  ('bird-2', 'bird', 2, 'bird-2', '玄凤鹦鹉', NULL, 1, 2, NULL, NULL),
  ('bird-3', 'bird', 2, 'bird-3', '牡丹鹦鹉', NULL, 1, 3, NULL, NULL),
  ('bird-4', 'bird', 2, 'bird-4', '文鸟', NULL, 1, 4, NULL, NULL),
  ('bird-5', 'bird', 2, 'bird-5', '珍珠鸟', NULL, 1, 5, NULL, NULL),
  ('bird-6', 'bird', 2, 'bird-6', '其他鸟类', NULL, 1, 6, NULL, NULL),
  ('reptile', '', 1, 'reptile', '爬宠', NULL, 1, 7, NULL, NULL),
  ('reptile-1', 'reptile', 2, 'reptile-1', '豹纹守宫', NULL, 1, 1, NULL, NULL),
  ('reptile-2', 'reptile', 2, 'reptile-2', '睫角守宫', NULL, 1, 2, NULL, NULL),
  ('reptile-3', 'reptile', 2, 'reptile-3', '鬃狮蜥', NULL, 1, 3, NULL, NULL),
  ('reptile-4', 'reptile', 2, 'reptile-4', '玉米蛇', NULL, 1, 4, NULL, NULL),
  ('reptile-5', 'reptile', 2, 'reptile-5', '球蟒', NULL, 0, 5, NULL, NULL),
  ('reptile-6', 'reptile', 2, 'reptile-6', '加州王蛇', NULL, 1, 6, NULL, NULL),
  ('reptile-7', 'reptile', 2, 'reptile-7', '牛奶蛇', NULL, 1, 7, NULL, NULL),
  ('reptile-8', 'reptile', 2, 'reptile-8', '猪鼻蛇', NULL, 1, 8, NULL, NULL),
  ('reptile-9', 'reptile', 2, 'reptile-9', '绿树蟒', NULL, 1, 9, NULL, NULL),
  ('reptile-10', 'reptile', 2, 'reptile-10', '巴西龟', NULL, 1, 10, NULL, NULL),
  ('reptile-11', 'reptile', 2, 'reptile-11', '草龟', NULL, 1, 11, NULL, NULL),
  ('reptile-12', 'reptile', 2, 'reptile-12', '角蛙', NULL, 1, 12, NULL, NULL),
  ('reptile-13', 'reptile', 2, 'reptile-13', '其他爬宠', NULL, 1, 13, NULL, NULL),
  ('aquatic', '', 1, 'aquatic', '水族', NULL, 1, 8, NULL, NULL),
  ('aquatic-1', 'aquatic', 2, 'aquatic-1', '金鱼', NULL, 1, 1, NULL, NULL),
  ('aquatic-2', 'aquatic', 2, 'aquatic-2', '锦鲤', NULL, 1, 2, NULL, NULL),
  ('aquatic-3', 'aquatic', 2, 'aquatic-3', '斗鱼', NULL, 1, 3, NULL, NULL),
  ('aquatic-4', 'aquatic', 2, 'aquatic-4', '孔雀鱼', NULL, 1, 4, NULL, NULL),
  ('aquatic-5', 'aquatic', 2, 'aquatic-5', '灯科鱼', NULL, 1, 5, NULL, NULL),
  ('aquatic-6', 'aquatic', 2, 'aquatic-6', '其他观赏鱼', NULL, 1, 6, NULL, NULL),
  ('exotic', '', 1, 'exotic', '其他异宠', NULL, 1, 9, NULL, NULL),
  ('exotic-1', 'exotic', 2, 'exotic-1', '蜜袋鼯', NULL, 1, 1, NULL, NULL),
  ('exotic-2', 'exotic', 2, 'exotic-2', '宠物貂', JSON_ARRAY('雪貂'), 1, 2, NULL, NULL),
  ('exotic-3', 'exotic', 2, 'exotic-3', '刺猬', NULL, 1, 3, NULL, NULL),
  ('exotic-4', 'exotic', 2, 'exotic-4', '其他异宠', NULL, 1, 4, NULL, NULL),
  ('large-wildcat', '', 1, 'large-wildcat', '猛兽', NULL, 0, 10, NULL, NULL),
  ('large-wildcat-1', 'large-wildcat', 2, 'large-wildcat-1', '老虎', NULL, 0, 1, NULL, NULL),
  ('large-wildcat-2', 'large-wildcat', 2, 'large-wildcat-2', '狮子', NULL, 0, 2, NULL, NULL),
  ('large-wildcat-3', 'large-wildcat', 2, 'large-wildcat-3', '猎豹', NULL, 0, 3, NULL, NULL),
  ('large-wildcat-4', 'large-wildcat', 2, 'large-wildcat-4', '雪豹', NULL, 0, 4, NULL, NULL),
  ('large-wildcat-5', 'large-wildcat', 2, 'large-wildcat-5', '花豹', NULL, 0, 5, NULL, NULL),
  ('large-wildcat-6', 'large-wildcat', 2, 'large-wildcat-6', '美洲豹', NULL, 0, 6, NULL, NULL),
  ('large-wildcat-7', 'large-wildcat', 2, 'large-wildcat-7', '其他猛兽', NULL, 0, 7, NULL, NULL)
ON DUPLICATE KEY UPDATE
  `parent_id` = VALUES(`parent_id`),
  `level` = VALUES(`level`),
  `code` = VALUES(`code`),
  `name` = VALUES(`name`),
  `aliases` = VALUES(`aliases`),
  `enabled` = VALUES(`enabled`),
  `sort_order` = VALUES(`sort_order`);
