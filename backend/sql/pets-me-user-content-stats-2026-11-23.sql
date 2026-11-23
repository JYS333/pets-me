-- 修正用户内容统计的存量口径：
-- post_count 仅统计已发布图片帖子，created_vote_count 统计已发布投票，like_count 回填帖子累计获赞。
UPDATE `pm_user_profile` p
LEFT JOIN (
  SELECT
    user_id,
    SUM(CASE
      WHEN review_status = 'published' AND card_type = 'image' THEN 1
      ELSE 0
    END) AS post_count,
    SUM(CASE
      WHEN review_status = 'published' AND card_type = 'vote' THEN 1
      ELSE 0
    END) AS created_vote_count,
    SUM(CASE
      WHEN review_status = 'published' THEN like_count
      ELSE 0
    END) AS like_count
  FROM posts
  GROUP BY user_id
) s ON s.user_id = p.user_id
SET
  p.post_count = COALESCE(s.post_count, 0),
  p.created_vote_count = COALESCE(s.created_vote_count, 0),
  p.like_count = COALESCE(s.like_count, 0),
  p.updated_at = CURRENT_TIMESTAMP(3);
