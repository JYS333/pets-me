package com.ruoyi.pets.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface CommunityMutationMapper
{
    @Insert("""
            INSERT IGNORE INTO post_likes(post_id, user_id, created_at)
            VALUES(#{postId}, #{userId}, CURRENT_TIMESTAMP(3))
            """)
    int insertLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Delete("DELETE FROM post_likes WHERE post_id = #{postId} AND user_id = #{userId}")
    int deleteLike(@Param("postId") Long postId, @Param("userId") Long userId);

    @Update("""
            UPDATE posts
            SET like_count = like_count + 1
            WHERE id = #{postId} AND review_status = 'online'
            """)
    int incrementLikeCount(@Param("postId") Long postId);

    @Update("""
            UPDATE posts
            SET like_count = GREATEST(like_count - 1, 0)
            WHERE id = #{postId}
            """)
    int decrementLikeCount(@Param("postId") Long postId);

    @Insert("""
            INSERT IGNORE INTO feed_dismissals(user_id, post_id, created_at)
            VALUES(#{userId}, #{postId}, CURRENT_TIMESTAMP(3))
            """)
    int insertDismissal(@Param("userId") Long userId, @Param("postId") Long postId);

    @Update("""
            UPDATE votes
            SET total_votes = total_votes + 1, updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{voteId} AND status = 'open' AND deadline_at > CURRENT_TIMESTAMP(3)
            """)
    int incrementVoteTotal(@Param("voteId") Long voteId);

    @Update("""
            UPDATE posts
            SET review_status = #{status},
                published_at = CASE
                    WHEN #{status} = 'online' AND published_at IS NULL THEN CURRENT_TIMESTAMP(3)
                    ELSE published_at
                END,
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{postId}
            """)
    int updatePostReviewStatus(@Param("postId") Long postId, @Param("status") String status);

    @Update("""
            UPDATE media_files
            SET status = 'published', expires_at = NULL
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
}
