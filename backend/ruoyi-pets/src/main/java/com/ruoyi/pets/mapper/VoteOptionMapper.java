package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.VoteOption;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface VoteOptionMapper extends BaseMapper<VoteOption>
{
    @Update("""
            UPDATE vote_options
            SET vote_count = vote_count + 1
            WHERE id = #{optionId} AND vote_id = #{voteId}
            """)
    int incrementVoteCount(@Param("voteId") Long voteId, @Param("optionId") Long optionId);

    @Update("""
            UPDATE vote_options
            SET vote_count = GREATEST(vote_count - 1, 0)
            WHERE id = #{optionId} AND vote_id = #{voteId}
            """)
    int decrementVoteCount(@Param("voteId") Long voteId, @Param("optionId") Long optionId);
}
