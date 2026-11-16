package com.ruoyi.pets.mapper;

import com.ruoyi.pets.domain.entity.PostImage;
import com.ruoyi.pets.domain.entity.VoteOption;
import com.ruoyi.pets.domain.query.FeedQuery;
import com.ruoyi.pets.domain.query.FeedRow;
import com.ruoyi.pets.domain.query.ReasonRow;
import com.ruoyi.pets.domain.entity.Pet;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CommunityQueryMapper
{
    List<FeedRow> selectFeed(FeedQuery query);

    FeedRow selectPostRow(@Param("postId") Long postId, @Param("viewerId") Long viewerId);

    List<FeedRow> selectMyPosts(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);

    List<FeedRow> selectMyVotes(
            @Param("userId") Long userId,
            @Param("viewerId") Long viewerId,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);

    List<ReasonRow> selectReasons(
            @Param("voteId") Long voteId,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);

    @Select("""
            SELECT id, post_id, media_file_id, image_url, width, height, sort_order, created_at
            FROM post_images
            WHERE post_id = #{postId}
            ORDER BY sort_order
            """)
    List<PostImage> selectPostImages(@Param("postId") Long postId);

    @Select("""
            SELECT id, name, species, breed, avatar_url
            FROM pets
            WHERE id = #{petId} AND status = 'normal' AND visibility = 'public'
            """)
    Pet selectPublicPetCard(@Param("petId") Long petId);

    List<VoteOption> selectVoteOptions(@Param("voteIds") List<Long> voteIds);

    @Select("""
            SELECT *
            FROM post_images
            WHERE media_file_id IN (
                SELECT media_file_id FROM post_images WHERE post_id = #{postId}
            )
            """)
    List<PostImage> findImagesReferencedByPost(@Param("postId") Long postId);

    @Select("""
            SELECT COUNT(*)
            FROM vote_ballots
            WHERE vote_id = #{voteId}
            """)
    long countReasons(@Param("voteId") Long voteId);

    @Select("""
            SELECT COUNT(*)
            FROM posts
            WHERE user_id = #{userId} AND review_status = 'online'
            """)
    long countPublishedPosts(@Param("userId") Long userId);

    @Select("""
            SELECT COUNT(*)
            FROM votes v
            JOIN posts p ON p.id = v.post_id
            WHERE p.user_id = #{userId} AND p.review_status = 'online'
            """)
    long countCreatedVotes(@Param("userId") Long userId);

    @Select("""
            SELECT COALESCE(SUM(p.like_count), 0)
            FROM posts p
            WHERE p.user_id = #{userId} AND p.review_status = 'online'
            """)
    long sumReceivedLikes(@Param("userId") Long userId);

    @Select("""
            SELECT COUNT(*)
            FROM vote_ballots vb
            JOIN votes v ON v.id = vb.vote_id
            WHERE vb.user_id = #{userId}
              AND v.deadline_at > #{now}
              AND v.status = 'open'
            """)
    long countOpenParticipations(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
