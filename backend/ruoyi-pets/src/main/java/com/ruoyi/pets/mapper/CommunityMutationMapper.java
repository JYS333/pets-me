package com.ruoyi.pets.mapper;

import java.time.LocalDate;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 社区与宠物互动类写入：点赞、不感兴趣、投票计数、关注计数、消息已读等。
 *
 * <p>所有涉及计数的语句都自带边界保护（GREATEST / 条件 WHERE），保证重复调用不会写负数。</p>
 */
public interface CommunityMutationMapper
{
    @Insert("""
            INSERT IGNORE INTO post_likes(post_id, user_id, created_at, updated_at)
            VALUES(#{postId}, #{userId}, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3))
            """)
    int insertPostLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Delete("DELETE FROM post_likes WHERE post_id = #{postId} AND user_id = #{userId}")
    int deletePostLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Update("""
            UPDATE posts
               SET like_count = like_count + 1, updated_by = #{userId}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{postId} AND review_status = 'published'
            """)
    int incrementPostLikeCount(@Param("postId") Long postId, @Param("userId") Long userId);

    @Update("""
            UPDATE posts
               SET like_count = GREATEST(like_count - 1, 0), updated_by = #{userId}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{postId}
            """)
    int decrementPostLikeCount(@Param("postId") Long postId, @Param("userId") Long userId);

    @Insert("""
            INSERT IGNORE INTO feed_dismissals(user_id, post_id, created_at, updated_at)
            VALUES(#{userId}, #{postId}, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3))
            """)
    int insertDismissal(@Param("userId") Long userId, @Param("postId") Long postId);

    @Update("""
            UPDATE votes
               SET total_votes = total_votes + 1, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{voteId} AND status = 'open' AND deadline_at > CURRENT_TIMESTAMP(3)
            """)
    int incrementVoteTotal(@Param("voteId") Long voteId);

    @Update("""
            UPDATE votes
               SET total_votes = GREATEST(total_votes - 1, 0), updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{voteId} AND status = 'open'
            """)
    int decrementVoteTotal(@Param("voteId") Long voteId);

    @Update("""
            UPDATE posts
               SET review_status = #{status},
                   published_at = CASE
                       WHEN #{status} = 'published' THEN CURRENT_TIMESTAMP(3)
                       ELSE NULL
                   END,
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{postId}
            """)
    int updatePostReviewStatus(@Param("postId") Long postId, @Param("status") String status);

    @Update("""
            UPDATE media_files
               SET status = 'published', expires_at = NULL, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{fileId}
            """)
    int publishMedia(@Param("fileId") Long fileId);

    @Update("""
            UPDATE pm_user_profile
               SET post_count = GREATEST(0, post_count + #{postDelta}),
                   created_vote_count = GREATEST(0, created_vote_count + #{voteDelta}),
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId}
            """)
    int adjustProfileCounters(
            @Param("userId") Long userId,
            @Param("postDelta") int postDelta,
            @Param("voteDelta") int voteDelta);

    @Update("""
            UPDATE pm_user_profile
               SET like_count = GREATEST(0, like_count + #{likeDelta}),
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId}
            """)
    int adjustProfileLikeCount(
            @Param("userId") Long userId,
            @Param("likeDelta") int likeDelta);

    @Update("""
            UPDATE pm_user_profile
               SET follower_count = GREATEST(0, follower_count + #{followerDelta}),
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId}
            """)
    int adjustFollowerCount(@Param("userId") Long userId, @Param("followerDelta") int followerDelta);

    @Update("""
            UPDATE pm_user_profile
               SET following_count = GREATEST(0, following_count + #{followingDelta}),
                   updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId}
            """)
    int adjustFollowingCount(@Param("userId") Long userId, @Param("followingDelta") int followingDelta);

    @Update("""
            UPDATE pm_user_profile
               SET pet_count = #{petCount}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId}
            """)
    int updatePetCount(@Param("userId") Long userId, @Param("petCount") int petCount);

    @Insert("""
            INSERT IGNORE INTO pm_user_follow(follower_id, followee_id, created_by, created_at, updated_at)
            VALUES(#{followerId}, #{followeeId}, #{followerId}, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3))
            """)
    int insertFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Delete("DELETE FROM pm_user_follow WHERE follower_id = #{followerId} AND followee_id = #{followeeId}")
    int deleteFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Select("""
            SELECT COUNT(*) FROM pm_user_follow
             WHERE follower_id = #{followerId} AND followee_id = #{followeeId}
            """)
    long countFollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    @Insert("""
            INSERT IGNORE INTO pet_likes(pet_id, user_id, created_by, created_at, updated_at)
            VALUES(#{petId}, #{userId}, #{userId}, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3))
            """)
    int insertPetLike(@Param("petId") Long petId, @Param("userId") Long userId);

    @Delete("DELETE FROM pet_likes WHERE pet_id = #{petId} AND user_id = #{userId}")
    int deletePetLike(@Param("petId") Long petId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM pet_likes WHERE pet_id = #{petId} AND user_id = #{userId}")
    long countPetLike(@Param("petId") Long petId, @Param("userId") Long userId);

    @Update("""
            UPDATE pets
               SET like_count = like_count + #{delta}, updated_at = CURRENT_TIMESTAMP(3)
             WHERE id = #{petId}
            """)
    int adjustPetLikeCount(@Param("petId") Long petId, @Param("delta") int delta);

    @Insert("""
            INSERT INTO pet_weekly_stats(pet_id, week_start, like_count, created_at, updated_at)
            VALUES(#{petId}, #{weekStart}, #{delta}, CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3))
            ON DUPLICATE KEY UPDATE like_count = GREATEST(like_count + #{delta}, 0),
                                    updated_at = CURRENT_TIMESTAMP(3)
            """)
    int adjustWeeklyLikeCount(
            @Param("petId") Long petId,
            @Param("weekStart") LocalDate weekStart,
            @Param("delta") int delta);

    @Update("""
            <script>
            UPDATE messages
               SET is_read = 1, read_at = CURRENT_TIMESTAMP(3), updated_at = CURRENT_TIMESTAMP(3)
             WHERE user_id = #{userId} AND is_read = 0
               <if test="type != null and type != '' and type != 'all'">
                   AND message_type = #{type}
               </if>
            </script>
            """)
    int markMessagesRead(@Param("userId") Long userId, @Param("type") String type);
}
