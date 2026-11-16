package com.ruoyi.pets.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.pets.domain.entity.Vote;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface VoteMapper extends BaseMapper<Vote>
{
    @Select("SELECT * FROM votes WHERE id = #{voteId} FOR UPDATE")
    Vote selectForUpdate(@Param("voteId") Long voteId);

    @Select("""
            SELECT *
            FROM votes
            WHERE status = 'open' AND deadline_at <= #{now}
            ORDER BY deadline_at, id
            LIMIT #{limit}
            """)
    List<Vote> selectExpired(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Update("""
            UPDATE votes
            SET status = 'closed', updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{voteId} AND status = 'open'
            """)
    int closeOpenVote(@Param("voteId") Long voteId);
}
