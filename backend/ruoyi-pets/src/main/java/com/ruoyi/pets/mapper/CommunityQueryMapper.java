package com.ruoyi.pets.mapper;

import com.ruoyi.pets.domain.query.PostPetRow;
import com.ruoyi.pets.domain.query.PostRow;
import com.ruoyi.pets.domain.query.ReasonRow;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 社区聚合查询：Feed、帖子详情、我的内容、投票、理由、榜单。
 *
 * <p>SQL 主体在 resources/mapper/pets/CommunityQueryMapper.xml；这里只保留少量注解查询。</p>
 */
public interface CommunityQueryMapper
{
    List<PostRow> selectFeed(
            @Param("viewerId") Long viewerId,
            @Param("contentType") String contentType,
            @Param("categoryL1Id") String categoryL1Id,
            @Param("sort") String sort,
            @Param("keyword") String keyword,
            @Param("viewerCategories") List<String> viewerCategories,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countFeed(
            @Param("viewerId") Long viewerId,
            @Param("contentType") String contentType,
            @Param("categoryL1Id") String categoryL1Id,
            @Param("keyword") String keyword);

    PostRow selectPostRow(@Param("postId") Long postId, @Param("viewerId") Long viewerId);

    List<PostRow> selectMyPosts(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countMyPosts(@Param("userId") Long userId);

    List<PostRow> selectMyVotes(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countMyVotes(@Param("userId") Long userId);

    List<PostRow> selectPublicPostsOfUser(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("limit") int limit);

    List<PostRow> selectPublicVotesOfUser(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("limit") int limit);

    /** 我参与的投票：按本人选票时间倒序，只含已发布投票。 */
    List<PostRow> selectParticipatedVotes(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    long countParticipatedVotes(@Param("userId") Long userId);

    /** 批量取帖子的关联宠物（最多 3 只），保持 sort_order 顺序。 */
    List<PostPetRow> selectLinkedPets(
            @Param("postIds") Collection<Long> postIds,
            @Param("viewerId") Long viewerId);

    List<ReasonRow> selectReasons(
            @Param("voteId") Long voteId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("""
            SELECT COUNT(*)
              FROM vote_ballots
             WHERE vote_id = #{voteId}
               AND reason IS NOT NULL
               AND reason <> ''
            """)
    long countReasonEntries(@Param("voteId") Long voteId);

    /** 校验 pm_user 是否存在且状态正常，避免为不存在的用户懒创建资料。 */
    @Select("SELECT id FROM pm_user WHERE id = #{userId} AND status = 0")
    Long selectActiveUserId(@Param("userId") Long userId);

    @Select("""
            SELECT COUNT(*)
              FROM posts
             WHERE user_id = #{userId}
               AND review_status = 'published'
               AND card_type = 'image'
            """)
    long countPublishedPosts(@Param("userId") Long userId);

    @Select("""
            SELECT COUNT(*)
              FROM votes v
              JOIN posts p ON p.id = v.post_id
             WHERE p.user_id = #{userId}
               AND p.review_status = 'published'
            """)
    long countCreatedVotes(@Param("userId") Long userId);

    @Select("""
            SELECT COALESCE(SUM(p.like_count), 0)
              FROM posts p
             WHERE p.user_id = #{userId}
               AND p.review_status = 'published'
            """)
    long sumReceivedLikes(@Param("userId") Long userId);

    // ---------------------------------------------------------------- 用户搜索与关注列表

    @Select("""
            <script>
            SELECT p.user_id, p.public_user_no, p.nickname, p.avatar_url, p.bio
              FROM pm_user_profile p
              JOIN pm_user u ON u.id = p.user_id
             WHERE u.status = 0
             <if test="keyword != null and keyword != ''">
               AND (p.nickname LIKE CONCAT('%', #{keyword}, '%')
                    OR p.public_user_no LIKE CONCAT(#{keyword}, '%'))
             </if>
             ORDER BY p.public_user_no
             LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<com.ruoyi.pets.domain.query.UserRow> searchUsers(
            @Param("keyword") String keyword,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
              FROM pm_user_profile p
              JOIN pm_user u ON u.id = p.user_id
             WHERE u.status = 0
             <if test="keyword != null and keyword != ''">
               AND (p.nickname LIKE CONCAT('%', #{keyword}, '%')
                    OR p.public_user_no LIKE CONCAT(#{keyword}, '%'))
             </if>
            </script>
            """)
    long countSearchUsers(@Param("keyword") String keyword);

    @Select("""
            SELECT p.user_id, p.public_user_no, p.nickname, p.avatar_url, p.bio, f.created_at AS followed_at
              FROM pm_user_follow f
              JOIN pm_user_profile p ON p.user_id = f.followee_id
             WHERE f.follower_id = #{userId}
             ORDER BY f.created_at DESC, f.followee_id DESC
             LIMIT #{limit} OFFSET #{offset}
            """)
    List<com.ruoyi.pets.domain.query.UserRow> selectFollowing(
            @Param("userId") Long userId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM pm_user_follow WHERE follower_id = #{userId}")
    long countFollowing(@Param("userId") Long userId);

    @Select("""
            SELECT p.user_id, p.public_user_no, p.nickname, p.avatar_url, p.bio, f.created_at AS followed_at
              FROM pm_user_follow f
              JOIN pm_user_profile p ON p.user_id = f.follower_id
             WHERE f.followee_id = #{userId}
             ORDER BY f.created_at DESC, f.follower_id DESC
             LIMIT #{limit} OFFSET #{offset}
            """)
    List<com.ruoyi.pets.domain.query.UserRow> selectFollowers(
            @Param("userId") Long userId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM pm_user_follow WHERE followee_id = #{userId}")
    long countFollowers(@Param("userId") Long userId);
}
